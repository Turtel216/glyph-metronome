package com.glyphmetronome.glyph

import com.glyphmetronome.core.BeatOutput
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.measureTime
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val BRIGHTNESS = 4000

// Brightness alone is hard to tell apart between flashes, so the first beat stays on longer.
private val ACCENT_FLASH = 200.milliseconds
private val REGULAR_FLASH = 120.milliseconds

/**
 * Flashes one light per beat, from top to bottom.
 *
 * Does nothing while the lights are unavailable,
 * and joins in when they become ready during playback.
 */
class GlyphBeatOutput(
    private val driver: GlyphDriver,
    private val scope: CoroutineScope,
    private val glyphDispatcher: CoroutineDispatcher,
) : BeatOutput {
    private var isSessionOpen = false
    private var turnOff: Job? = null

    override fun onStart() = followStatus()

    override fun onBeat(indexInBar: Int) {
        turnOff?.cancel()
        followStatus()
        if (isSessionOpen) flash(indexInBar)
    }

    override fun onStop() {
        turnOff?.cancel()
        closeSession()
    }

    private fun flash(indexInBar: Int) {
        val elapsed = measureTime { driver.write(only(indexInBar)) }
        turnOff = scope.launch(glyphDispatcher) {
            delay(flashLength(indexInBar) - elapsed)
            driver.write(allOff())
        }
    }

    /** A lost connection ends the session, so the lights need a new one when they come back. */
    private fun followStatus() {
        if (driver.status.value != GlyphStatus.Ready) {
            closeSession()
        } else if (!isSessionOpen) {
            driver.openSession()
            isSessionOpen = true
        }
    }

    private fun closeSession() {
        if (!isSessionOpen) return
        driver.write(allOff())
        driver.closeSession()
        isSessionOpen = false
    }
}

private fun flashLength(indexInBar: Int): Duration = if (indexInBar == 0) ACCENT_FLASH else REGULAR_FLASH

private fun only(light: Int) = IntArray(LIGHT_COUNT) { if (it == light) BRIGHTNESS else 0 }

private fun allOff() = IntArray(LIGHT_COUNT)
