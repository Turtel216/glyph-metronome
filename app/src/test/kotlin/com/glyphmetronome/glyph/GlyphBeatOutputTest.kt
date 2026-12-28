package com.glyphmetronome.glyph

import com.glyphmetronome.core.BeatOutput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class GlyphBeatOutputTest {

    private val off = Call.Write(listOf(0, 0, 0, 0))
    private val driver = FakeGlyphDriver()

    @Test
    fun `each beat lights its own light at full brightness`() = runTest {
        val output = output()

        output.onStart()
        playBar(output)
        output.onStop()

        val flashes = listOf(
            listOf(4000, 0, 0, 0),
            listOf(0, 4000, 0, 0),
            listOf(0, 0, 4000, 0),
            listOf(0, 0, 0, 4000),
        ).flatMap { listOf(Call.Write(it), off) }
        assertEquals(listOf(Call.Open) + flashes + off + Call.Close, driver.calls)
    }

    @Test
    fun `the first beat stays on longer than the others`() = runTest {
        val output = output()

        output.onStart()
        assertEquals(
            listOf(200, 120, 120, 120).map { it.milliseconds },
            (0..3).map { beat -> output.onBeat(beat); timeUntilOff() },
        )
    }

    @Test
    fun `a beat that comes early replaces the last flash`() = runTest {
        val output = output()

        output.onStart()
        output.onBeat(0)
        advanceTimeBy(100.milliseconds)
        output.onBeat(1)
        advanceUntilIdle()

        assertEquals(
            listOf(Call.Open, Call.Write(listOf(4000, 0, 0, 0)), Call.Write(listOf(0, 4000, 0, 0)), off),
            driver.calls,
        )
    }

    @Test
    fun `stopping during a flash turns the lights off once`() = runTest {
        val output = output()

        output.onStart()
        output.onBeat(0)
        output.onStop()
        advanceUntilIdle()

        assertEquals(
            listOf(Call.Open, Call.Write(listOf(4000, 0, 0, 0)), off, Call.Close),
            driver.calls,
        )
    }

    @Test
    fun `nothing is written while the lights are unavailable`() = runTest {
        driver.status.value = GlyphStatus.Unavailable(GlyphStatus.Reason.WrongDevice)
        val output = output()

        output.onStart()
        playBar(output)
        output.onStop()

        assertEquals(emptyList(), driver.calls)
    }

    @Test
    fun `lights that become ready during playback join in`() = runTest {
        driver.status.value = GlyphStatus.Connecting
        val output = output()

        output.onStart()
        output.onBeat(0)
        driver.status.value = GlyphStatus.Ready
        output.onBeat(1)

        assertEquals(listOf(Call.Open, Call.Write(listOf(0, 4000, 0, 0))), driver.calls)
    }

    @Test
    fun `a new session is opened after the connection was lost`() = runTest {
        val output = output()

        output.onStart()
        driver.status.value = GlyphStatus.Unavailable(GlyphStatus.Reason.Failed)
        output.onBeat(0)
        driver.status.value = GlyphStatus.Ready
        output.onBeat(1)

        assertEquals(
            listOf(Call.Open, off, Call.Close, Call.Open, Call.Write(listOf(0, 4000, 0, 0))),
            driver.calls,
        )
    }

    private fun TestScope.output() =
        GlyphBeatOutput(driver, scope = this, glyphDispatcher = StandardTestDispatcher(testScheduler))

    private fun TestScope.playBar(output: BeatOutput) = (0..3).forEach { beat ->
        output.onBeat(beat)
        advanceUntilIdle()
    }

    /** Moves the time forward until the last flash ends. */
    private fun TestScope.timeUntilOff(): Duration {
        val start = testScheduler.currentTime
        advanceUntilIdle()
        assertEquals(off, driver.calls.last())
        return (testScheduler.currentTime - start).milliseconds
    }
}
