package com.glyphmetronome.core

private const val NANOS_PER_SECOND = 1_000_000_000L

/**
 * Turns a frame number into the time that frame is heard.
 *
 * One thread may update the clock while another reads it. Each update allocates a small object, so
 * keep updates off the audio thread.
 */
class BeatClock(
    private val sampleRate: Int,
) {
    private data class Timestamp(
        val frame: Long,
        val nanoTime: Long,
    )

    @Volatile
    private var latest: Timestamp? = null

    /** Tells the clock that [frame] was heard at [nanoTime]. */
    fun update(
        frame: Long,
        nanoTime: Long,
    ) {
        latest = Timestamp(frame, nanoTime)
    }

    /** Forgets the last timestamp.*/
    fun reset() {
        latest = null
    }

    /** The time on the same clock as the updates, or null when there has been no update yet. */
    fun nanoTimeOf(frame: Long): Long? =
        latest?.let { it.nanoTime + (frame - it.frame) * NANOS_PER_SECOND / sampleRate }
}
