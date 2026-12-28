package com.glyphmetronome.audio

import com.glyphmetronome.core.BeatClock
import com.glyphmetronome.core.BeatQueue
import com.glyphmetronome.core.Tempo
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Beats are known only shortly before they are heard, so the lights cannot come much earlier.
private val LIGHT_OFFSETS = (-50).milliseconds..200.milliseconds

/** Starts and stops the clicks and the beats that follow them..*/
class MetronomeController(
    private val player: ClickPlayer,
    private val dispatcher: BeatDispatcher,
    scope: CoroutineScope,
    private val log: (String) -> Unit,
) {
    private val _tempo = MutableStateFlow(Tempo(120))
    private val _lightOffset = MutableStateFlow(Duration.ZERO)
    private val _isPlaying = MutableStateFlow(false)

    // Stays true after a stop until the sound and the lights have really ended.
    private val isActive = MutableStateFlow(false)

    val tempo: StateFlow<Tempo> = _tempo.asStateFlow()
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    /** How long the lights wait after each click. They come before the click when this is negative. */
    val lightOffset: StateFlow<Duration> = _lightOffset.asStateFlow()

    /**
     * Null until the first second has been played. The last result stays after a stop.
     *
     * Collecting this is also what plays the clicks.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val underruns: StateFlow<Underruns?> = _isPlaying
        .flatMapLatest { isPlaying -> if (isPlaying) playback() else emptyFlow() }
        .stateIn(scope, SharingStarted.Eagerly, null)

    fun start() {
        _isPlaying.value = true
    }

    fun stop() {
        _isPlaying.value = false
    }

    /** Returns once the sound has ended and the lights are off. */
    suspend fun stopAndWait() {
        stop()
        isActive.first { !it }
    }

    fun setTempo(tempo: Tempo) {
        _tempo.value = tempo
    }

    /** Moves a value outside the allowed range to the nearest limit. */
    fun setLightOffset(offset: Duration) {
        _lightOffset.value = offset.coerceIn(LIGHT_OFFSETS)
    }

    private fun playback(): Flow<Underruns?> =
        clicksWithBeats()
            .toUnderruns()
            .onEach { log("$it") }
            .onStart<Underruns?> {
                isActive.value = true
                log("Playback started at ${tempo.value.bpm} BPM")
                emit(null)
            }
            .onCompletion {
                isActive.value = false
                log("Playback stopped")
            }
            .catch { error ->
                log("Playback failed: $error")
                stop()
            }

    private fun clicksWithBeats(): Flow<Int> = channelFlow {
        val clock = BeatClock(player.sampleRate)
        val beats = BeatQueue()
        launch { dispatcher.dispatch(beats, clock, lightOffset) }
        player.play(tempo, clock, beats).collect(::send)
    }

}
