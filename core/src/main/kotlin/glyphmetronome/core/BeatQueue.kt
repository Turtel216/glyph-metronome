package com.glyphmetronome.core

private const val CAPACITY = 16

/**
 * Carries beats from the audio thread to one other thread.
 */
class BeatQueue : BeatListener {
    private val indexes = IntArray(CAPACITY)
    private val frames = LongArray(CAPACITY)

    // Each count is changed by one thread only.
    @Volatile
    private var added = 0L

    @Volatile
    private var taken = 0L

    /** Drops the beat when the queue is full, because the audio thread must never wait. */
    override fun onBeatRendered(indexInBar: Int, frame: Long) {
        val position = added
        if (position - taken == CAPACITY.toLong()) return

        val slot = (position % CAPACITY).toInt()
        indexes[slot] = indexInBar
        frames[slot] = frame
        added = position + 1
    }

    /** Takes the oldest beat, or returns null when there is none. */
    fun poll(): ScheduledBeat? {
        val position = taken
        if (position == added) return null

        val slot = (position % CAPACITY).toInt()
        return ScheduledBeat(indexes[slot], frames[slot]).also { taken = position + 1 }
    }
}
