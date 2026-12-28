package com.glyphmetronome.audio

import com.glyphmetronome.core.BeatListener
import com.glyphmetronome.core.Tempo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface ClickPlayer {
    /**
     * Plays clicks for as long as the flow is collected, and fails if the audio stops working.
     *
     * Emits the total number of underruns after the first second, then again each time it changes.
     * The [listener] is called on the audio thread.
     */
    fun play(
        tempo: StateFlow<Tempo>,
        listener: BeatListener,
    ): Flow<Int>
}
