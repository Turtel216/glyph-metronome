package com.glyphmetronome.audio

import com.glyphmetronome.core.BeatListener
import com.glyphmetronome.core.Tempo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

/** Starts and stops the clicks.*/
class MetronomeController(
    private val player: ClickPlayer,
    scope: CoroutineScope,
    private val log: (String) -> Unit,
) {
    private val _tempo = MutableStateFlow(Tempo(120))
    private val _isPlaying = MutableStateFlow(false)

    val tempo: StateFlow<Tempo> = _tempo.asStateFlow()
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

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

    private fun playback(): Flow<Underruns?> =
        player.play(tempo, BeatListener { _, _ -> })
            .toUnderruns()
            .onEach { log("$it") }
            .onStart<Underruns?> {
                log("Playback started at ${tempo.value.bpm} BPM")
                emit(null)
            }
            .onCompletion { log("Playback stopped") }
            .catch { error ->
                log("Playback failed: $error")
                stop()
            }
}
