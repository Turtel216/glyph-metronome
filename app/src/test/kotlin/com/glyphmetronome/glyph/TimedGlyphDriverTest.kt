package com.glyphmetronome.glyph

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TimedGlyphDriverTest {

    private val driver = FakeGlyphDriver()
    private val logs = mutableListOf<String>()
    private val timed = TimedGlyphDriver(driver, logs::add)

    @Test
    fun `every call reaches the driver`() {
        timed.playOneFlash()

        assertEquals(listOf(Call.Open, Call.Write(listOf(1, 2, 3, 4)), Call.Close), driver.calls)
    }

    @Test
    fun `each session gets its own summary`() {
        repeat(2) { timed.playOneFlash() }

        val summaries = logs.filter { it.startsWith("Summary") }
        assertEquals(2, summaries.size)
        assertTrue(summaries.all { "count=1" in it })
    }

    private fun GlyphDriver.playOneFlash() {
        openSession()
        write(intArrayOf(1, 2, 3, 4))
        closeSession()
    }
}
