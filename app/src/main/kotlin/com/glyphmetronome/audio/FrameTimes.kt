package com.glyphmetronome.audio

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** A frame and the time it is heard, on the clock of System.nanoTime. */
data class FrameTime(val frame: Long, val nanoTime: Long)

private val SHORTEST_PAUSE = 10.milliseconds
private val LONGEST_PAUSE = 10.seconds
private val ESTIMATE_PAUSE = 1.seconds

// About 150 ms.
private const val MAX_MISSES = 15

/**
 * Reads when frames are heard, for as long as the flow is collected.
 *
 * Audio timestamps can stand still for a moment after the start, so one counts only when its frame
 * has moved since the last read. The first ones are also the least exact. Reads are therefore
 * frequent in the beginning and then slow down to one every 10 seconds.
 *
 * Uses the [estimate] while there are no useful timestamps.
 */
fun frameTimes(timestamp: () -> FrameTime?, estimate: () -> FrameTime?): Flow<FrameTime> = flow {
    var last: FrameTime? = null
    var pause = SHORTEST_PAUSE
    var misses = 0

    while (true) {
        val next = timestamp()
        if (next != null && next.hasMovedSince(last)) {
            emit(next)
            misses = 0
            pause = (pause * 2).coerceAtMost(LONGEST_PAUSE)
        } else if (++misses < MAX_MISSES) {
            pause = SHORTEST_PAUSE
        } else {
            estimate()?.let { emit(it) }
            pause = ESTIMATE_PAUSE
        }
        last = next
        delay(pause)
    }
}

private fun FrameTime.hasMovedSince(last: FrameTime?) = last != null && frame > last.frame
