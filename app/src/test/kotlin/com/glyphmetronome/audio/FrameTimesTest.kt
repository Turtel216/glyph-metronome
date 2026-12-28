package com.glyphmetronome.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

private const val ESTIMATED_FRAME = -1L

@OptIn(ExperimentalCoroutinesApi::class)
class FrameTimesTest {

    @Test
    fun `a timestamp counts once its frame moves`() = runTest {
        val reads = collectFor(200.milliseconds) { if (currentTime < 50) 0L else currentTime }

        assertEquals(50, reads.first().at)
        assertTrue(reads.none { it.isEstimate })
    }

    @Test
    fun `reads slow down to one every ten seconds`() = runTest {
        val gaps = collectFor(2.minutes) { currentTime }.map { it.at }.zipWithNext { a, b -> b - a }

        assertEquals(listOf(20L, 40L, 80L), gaps.take(3))
        assertTrue(gaps.zipWithNext().all { (a, b) -> a <= b })
        assertEquals(10_000, gaps.last())
    }

    @Test
    fun `without timestamps it estimates before the first beat is heard`() = runTest {
        val reads = collectFor(5.seconds) { null }

        assertTrue(reads.first().at <= 200)
        assertTrue(reads.all { it.isEstimate })
    }

    @Test
    fun `it returns to timestamps when they come back`() = runTest {
        val reads = collectFor(1.minutes) { currentTime.takeIf { it > 5_000 } }

        val (before, after) = reads.partition { it.at <= 6_000 }
        assertTrue(before.all { it.isEstimate })
        assertTrue(after.isNotEmpty() && after.none { it.isEstimate })
    }

    @Test
    fun `it estimates again when timestamps stop moving`() = runTest {
        val reads = collectFor(1.minutes) { currentTime.coerceAtMost(3_000) }

        assertTrue(reads.first().at < 200 && !reads.first().isEstimate)
        assertTrue(reads.last().isEstimate)
    }

    private fun TestScope.collectFor(duration: Duration, frame: () -> Long?): List<Read> = buildList {
        val job = backgroundScope.launch {
            frameTimes(
                timestamp = { frame()?.let { FrameTime(it, nanoTime = 0) } },
                estimate = { FrameTime(ESTIMATED_FRAME, nanoTime = 0) },
            ).collect { add(Read(at = currentTime, isEstimate = it.frame == ESTIMATED_FRAME)) }
        }
        advanceTimeBy(duration)
        job.cancel()
    }
}

private data class Read(val at: Long, val isEstimate: Boolean)
