package com.glyphmetronome.audio

import com.glyphmetronome.core.BeatClock
import com.glyphmetronome.core.BeatOutput
import com.glyphmetronome.core.BeatQueue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private const val NANOS_PER_MILLI = 1_000_000L

@OptIn(ExperimentalCoroutinesApi::class)
class BeatDispatcherTest {

    private val beats = BeatQueue()

    // One frame per millisecond keeps the numbers readable.
    private val clock = BeatClock(sampleRate = 1_000)
    private val offset = MutableStateFlow(Duration.ZERO)
    private val output = RecordingOutput()

    // Time that passes while an output blocks the thread.
    private var blockedMillis = 0L

    @Test
    fun `beats are shown when they are heard`() = runTest {
        clock.update(frame = 0, nanoTime = 100 * NANOS_PER_MILLI)
        start()
        listOf(200L, 700L, 1_200L).forEachIndexed(beats::onBeatRendered)

        advanceTimeBy(2_000.milliseconds)

        assertEquals(listOf(0 to 300L, 1 to 800L, 2 to 1_300L), output.shown)
    }

    @Test
    fun `the offset moves beats both ways and applies to waiting beats`() = runTest {
        clock.update(frame = 0, nanoTime = 0)
        start()
        beats.onBeatRendered(0, 500)
        advanceTimeBy(100.milliseconds)
        offset.value = (-20).milliseconds
        advanceTimeBy(500.milliseconds)
        offset.value = 40.milliseconds
        beats.onBeatRendered(1, 1_000)
        advanceTimeBy(1_000.milliseconds)

        assertEquals(listOf(0 to 480L, 1 to 1_040L), output.shown)
    }

    @Test
    fun `beats wait until the clock is set`() = runTest {
        start()
        beats.onBeatRendered(0, 200)
        advanceTimeBy(150.milliseconds)
        assertTrue(output.shown.isEmpty())

        clock.update(frame = 0, nanoTime = 0)
        advanceTimeBy(100.milliseconds)
        assertEquals(listOf(0 to 200L), output.shown)
    }

    @Test
    fun `beats missed while the output was busy are skipped`() = runTest {
        clock.update(frame = 0, nanoTime = 0)
        output.onShow = { if (it == 0) blockedMillis = 600 }
        start()
        listOf(100L, 350L, 600L, 850L).forEachIndexed(beats::onBeatRendered)

        advanceTimeBy(1_000.milliseconds)

        assertEquals(listOf(0, 3), output.shown.map { it.first })
    }

    @Test
    fun `the output stops before the job ends`() = runTest {
        clock.update(frame = 0, nanoTime = 0)
        val job = start()
        beats.onBeatRendered(0, 100)
        runCurrent()
        assertEquals(1, output.starts)

        job.cancelAndJoin()

        assertEquals(1, output.stops)
        assertTrue(output.shown.isEmpty())
    }

    @Test
    fun `the current beat changes when it is heard and clears at the end`() = runTest {
        clock.update(frame = 0, nanoTime = 0)
        val dispatcher = dispatcher()
        val job = backgroundScope.launch { dispatcher.dispatch(beats, clock, offset) }
        listOf(100L, 600L).forEachIndexed(beats::onBeatRendered)

        advanceTimeBy(50.milliseconds)
        assertNull(dispatcher.currentBeat.value)
        advanceTimeBy(500.milliseconds)
        assertEquals(0, dispatcher.currentBeat.value)
        advanceTimeBy(500.milliseconds)
        assertEquals(1, dispatcher.currentBeat.value)

        job.cancelAndJoin()
        assertNull(dispatcher.currentBeat.value)
    }


    private fun TestScope.start() = backgroundScope.launch {
        output.now = { currentTime + blockedMillis }
        dispatcher().dispatch(beats, clock, offset)
    }
        private fun TestScope.dispatcher() = BeatDispatcher(
        output = output,
        thread = StandardTestDispatcher(testScheduler),
        nanoTime = { (currentTime + blockedMillis) * NANOS_PER_MILLI },
        log = {},
    )

}

private class RecordingOutput : BeatOutput {
    var now: () -> Long = { 0 }
    var onShow: (Int) -> Unit = {}
    var starts = 0
    var stops = 0

    /** Each beat with the time it was shown, in milliseconds. */
    val shown = mutableListOf<Pair<Int, Long>>()

    override fun onStart() { starts++ }

    override fun onBeat(indexInBar: Int) {
        shown += indexInBar to now()
        onShow(indexInBar)
    }

    override fun onStop() { stops++ }
}
