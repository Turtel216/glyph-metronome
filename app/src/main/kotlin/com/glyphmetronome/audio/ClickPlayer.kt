package com.glyphmetronome.audio

import com.glyphmetronome.core.BeatClock
import com.glyphmetronome.core.BeatListener
import com.glyphmetronome.core.Tempo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface ClickPlayer {
    /** The best sample rate for the current audio device. */
    val sampleRate: Int

    /**
     * Plays clicks for as long as the flow is collected, and fails if the audio stops working.
     *
     * Emits the total number of underruns after the first second, then again each time it changes.
     * Plays at the sample rate of the [clock] and keeps the clock up to date. The [listener] is
     * called on the audio thread.
     */
    fun play(
        tempo: StateFlow<Tempo>,
        hasAccent: StateFlow<Boolean>,
        clock: BeatClock,
        listener: BeatListener,
    ): Flow<Int>
}
