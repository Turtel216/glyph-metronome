package com.glyphmetronome.lighttest

import com.glyphmetronome.glyph.LIGHT_COUNT
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** One brightness level per light, held for a while. */
data class LightFrame(
    val levels: List<Int>,
    val duration: Duration,
)

private const val FULL = 4000
private const val DIM = 1500
private const val MAX = 4095

private val LIGHTS = 0 until LIGHT_COUNT
private val OFF = List(LIGHT_COUNT) { 0 }
private val FLASH = 120.milliseconds

/** The parts of the light test, in the order they are shown. */
enum class LightPhase(
    val frames: List<LightFrame>,
) {
    /** Time to turn the phone over. */
    GetReady(listOf(dark(3.seconds))),

    /** Each light on its own at the same brightness. */
    Order(repeated(3) { LIGHTS.flatMap { flash(only(it, FULL), on = 500.milliseconds, off = 100.milliseconds) } }),

    /** The first light bright and the others dim, two flashes per second. */
    Accent(repeated(8) { beats(500.milliseconds) }),

    /** Four levels next to each other. */
    Compare(
        listOf(listOf(FULL, DIM, FULL, DIM), listOf(FULL, 2500, DIM, 500))
            .flatMap { flash(it, on = 4.seconds, off = 1.seconds) },
    ),

    /** All lights together, one flash per level, from darkest to brightest. */
    Ramp(
        listOf(10, 50, 100, 200, 400, 800, DIM, 2500, FULL, MAX)
            .flatMap { level -> flash(LIGHTS.map { level }, on = 1500.milliseconds, off = 500.milliseconds) },
    ),

    /** The accent pattern again at four flashes per second. */
    Fast(repeated(8) { beats(250.milliseconds) }),
}

private fun beats(interval: Duration): List<LightFrame> =
    LIGHTS.flatMap { light ->
        flash(only(light, if (light == 0) FULL else DIM), on = FLASH, off = interval - FLASH)
    }

private fun flash(
    levels: List<Int>,
    on: Duration,
    off: Duration,
) = listOf(LightFrame(levels, on), dark(off))

private fun dark(duration: Duration) = LightFrame(OFF, duration)

private fun only(
    light: Int,
    level: Int,
) = LIGHTS.map { if (it == light) level else 0 }

private fun repeated(
    times: Int,
    block: () -> List<LightFrame>,
) = List(times) { block() }.flatten()
