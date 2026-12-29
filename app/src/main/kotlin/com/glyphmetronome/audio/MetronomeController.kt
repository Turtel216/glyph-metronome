package com.glyphmetronome.audio

import com.glyphmetronome.core.BeatClock
import com.glyphmetronome.core.BeatQueue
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


/** Starts and stops the clicks and the beats that follow them..*/
class MetronomeController(
    private val player: ClickPlayer,
    private val dispatcher: BeatDispatcher,
    private val audioAccess: AudioAccess,
    private val settings: PlaybackSettings,
    scope: CoroutineScope,
    private val log: (String) -> Unit,
) : Metronome {
    private val _isPlaying = MutableStateFlow(false)

    // Stays true after a stop until the sound and the lights have really ended.
    private val isActive = MutableStateFlow(false)

    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    override val currentBeat: StateFlow<Int?> = dispatcher.currentBeat


    /**
     * Null until the first second has been played. The last result stays after a stop.
     *
     * Collecting this is also what plays the clicks.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val underruns: StateFlow<Underruns?> = _isPlaying
        .flatMapLatest { isPlaying -> if (isPlaying) playback() else emptyFlow() }
        .stateIn(scope, SharingStarted.Eagerly, null)

    override fun start() {
        _isPlaying.value = true
    }

    override fun stop() {
        _isPlaying.value = false
    }

    /** Returns once the sound has ended and the lights are off. */
    suspend fun stopAndWait() {
        stop()
        isActive.first { !it }
    }

    private fun playback(): Flow<Underruns?> =
        clicksWhileAllowed()
            .toUnderruns()
            .onEach { log("$it") }
            .onStart<Underruns?> {
                isActive.value = true
                log("Playback started at ${settings.tempo.value.bpm} BPM")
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

    /** Playback does not resume by itself, so losing the sound counts as a stop. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun clicksWhileAllowed(): Flow<Int> =
        audioAccess.hold().flatMapLatest { isAllowed ->
            if (isAllowed) {
                clicksWithBeats()
            } else {
                log("The sound is needed elsewhere")
                stop()
                emptyFlow()
            }
        }

    private fun clicksWithBeats(): Flow<Int> = channelFlow {
        val clock = BeatClock(player.sampleRate)
        val beats = BeatQueue()
        launch { dispatcher.dispatch(beats, clock, settings.lightOffset) }
        player.play(settings.tempo, settings.hasAccent, clock, beats).collect(::send)
    }

}
