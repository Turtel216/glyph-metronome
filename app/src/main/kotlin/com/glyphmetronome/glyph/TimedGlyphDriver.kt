package com.glyphmetronome.glyph

import kotlin.time.Duration
import kotlin.time.measureTime

/** Logs how long each write takes, and a summary when the session closes. */
class TimedGlyphDriver(
    private val driver: GlyphDriver,
    private val log: (String) -> Unit,
) : GlyphDriver by driver {

    private val durations = mutableListOf<Duration>()

    override fun write(levels: IntArray) {
        val elapsed = measureTime { driver.write(levels) }
        durations += elapsed
        log("Lights ${levels.asList()} took $elapsed")
    }

    override fun closeSession() {
        driver.closeSession()
        durations.toCallTimes()?.let { log("Summary: $it") }
        durations.clear()
    }
}
