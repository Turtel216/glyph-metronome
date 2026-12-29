package com.glyphmetronome.glyph

import com.glyphmetronome.core.BeatOutput
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlin.time.measureTime
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val BRIGHTNESS = 4000

// Brightness alone is hard to tell apart between flashes, so the first beat stays on longer.
private val ACCENT_FLASH = 200.milliseconds
private val REGULAR_FLASH = 120.milliseconds

/**
 * Flashes one light per beat, from top to bottom.
 *
 * Does nothing while the lights turned off
 * or unavailable, and joins in when that changes during playback.

 */
class GlyphBeatOutput(
    private val driver: GlyphDriver,
    private val isEnabled: StateFlow<Boolean>,
    private val hasAccent: StateFlow<Boolean>,
    private val scope: CoroutineScope,
    private val glyphDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) : BeatOutput {
    private var isSessionOpen = false
    private var turnOff: Job? = null

    override fun onStart() = openOrCloseSession()

    override fun onBeat(indexInBar: Int) {
        turnOff?.cancel()
        openOrCloseSession()
        if (isSessionOpen) flash(indexInBar)
    }

    override fun onStop() {
        turnOff?.cancel()
        closeSession()
    }

    private fun flash(indexInBar: Int) {
        val elapsed = timeSource.measureTime { driver.write(only(indexInBar)) }
        turnOff = scope.launch(glyphDispatcher) {
            delay(flashLength(isAccent = hasAccent.value && indexInBar == 0) - elapsed)
            driver.write(allOff())
        }
    }

    /** A lost connection ends the session, so the lights need a new one when they come back. */
    private fun openOrCloseSession() {
        if (!isEnabled.value || driver.status.value != GlyphStatus.Ready) {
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

private fun flashLength(isAccent: Boolean): Duration = if (isAccent) ACCENT_FLASH else REGULAR_FLASH

private fun only(light: Int) = IntArray(LIGHT_COUNT) { if (it == light) BRIGHTNESS else 0 }

private fun allOff() = IntArray(LIGHT_COUNT)
