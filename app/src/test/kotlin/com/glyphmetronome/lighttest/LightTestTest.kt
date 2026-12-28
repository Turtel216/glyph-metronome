package com.glyphmetronome.lighttest

import com.glyphmetronome.glyph.GlyphDriver
import com.glyphmetronome.glyph.GlyphStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class LightTestTest {
    private val off = Call.Write(listOf(0, 0, 0, 0))
    private val driver = FakeGlyphDriver()

    @Test
    fun `a full run plays every frame inside one session`() =
        runTest {
            val lightTest = lightTest()

            lightTest.toggle()
            advanceUntilIdle()

            val frames = LightPhase.entries.flatMap { it.frames }.map { Call.Write(it.levels) }
            assertEquals(listOf(Call.Open) + frames + off + Call.Close, driver.calls)
            assertNull(lightTest.state.value.phase)
            assertEquals(frames.size, assertNotNull(lightTest.state.value.callTimes).count)
        }

    @Test
    fun `pressing the button again turns the lights off`() =
        runTest {
            val lightTest = lightTest()

            lightTest.toggle()
            advanceTimeBy(3.2.seconds)
            assertEquals(LightPhase.Order, lightTest.state.value.phase)
            lightTest.toggle()
            advanceUntilIdle()

            assertEquals(listOf(off, Call.Close), driver.calls.takeLast(2))
            assertNull(lightTest.state.value.phase)
        }

    @Test
    fun `stop returns after the session is closed`() =
        runTest {
            val lightTest = lightTest()

            lightTest.toggle()
            advanceTimeBy(3.2.seconds)
            lightTest.stop()

            assertEquals(listOf(off, Call.Close), driver.calls.takeLast(2))
        }

    @Test
    fun `losing the lights ends the run`() =
        runTest {
            val lightTest = lightTest()

            lightTest.toggle()
            advanceTimeBy(3.2.seconds)
            val callsBefore = driver.calls.size
            driver.status.value = GlyphStatus.Unavailable(GlyphStatus.Reason.Failed)
            advanceUntilIdle()

            assertEquals(listOf(off, Call.Close), driver.calls.drop(callsBefore))
            assertNull(lightTest.state.value.phase)
        }

    private fun TestScope.lightTest() = LightTest(driver, scope = this, glyphDispatcher = StandardTestDispatcher(testScheduler), log = {})
}

private sealed interface Call {
    data object Open : Call

    data object Close : Call

    data class Write(
        val levels: List<Int>,
    ) : Call
}

private class FakeGlyphDriver : GlyphDriver {
    override val status = MutableStateFlow<GlyphStatus>(GlyphStatus.Ready)
    val calls = mutableListOf<Call>()

    override fun connect() = Unit

    override fun openSession() {
        calls += Call.Open
    }

    override fun write(levels: IntArray) {
        calls += Call.Write(levels.toList())
    }

    override fun closeSession() {
        calls += Call.Close
    }

    override fun disconnect() = Unit
}
