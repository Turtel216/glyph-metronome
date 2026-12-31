package com.glyphmetronome.core

const val BEATS_PER_BAR = 4

/** A beat placed on the audio stream. [indexInBar] is 0 to 3. */
data class ScheduledBeat(
    val indexInBar: Int,
    val frame: Long,
)

/**
 * Hears about each beat while its click is being rendered.
 *
 * This runs on the audio thread. */
fun interface BeatListener {
    fun onBeatRendered(
        indexInBar: Int,
        frame: Long,
    )
}
