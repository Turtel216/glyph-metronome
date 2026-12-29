package com.glyphmetronome.core

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

private const val ACCENT_HERTZ = 1500.0
private const val REGULAR_HERTZ = 1000.0
private const val CLICK_SECONDS = 0.04
private const val PEAK = 0.8

/** The samples of each click, between -1 and 1. */
class ClickSounds(
    private val accent: FloatArray,
    private val regular: FloatArray,
) {
    /** The first beat of the bar gets the accent, unless accents are turned off. */
    fun forBeat(indexInBar: Int, hasAccent: Boolean): FloatArray =
        if (hasAccent && indexInBar == 0) accent else regular

    companion object {
        fun generate(sampleRate: Int) =
            ClickSounds(
                accent = click(ACCENT_HERTZ, sampleRate),
                regular = click(REGULAR_HERTZ, sampleRate),
            )
    }
}

/** A short tone that starts loud and fades to silence. */
private fun click(
    hertz: Double,
    sampleRate: Int,
): FloatArray {
    val size = (CLICK_SECONDS * sampleRate).toInt()
    return FloatArray(size) { frame ->
        val tone = sin(2 * PI * hertz * frame / sampleRate)
        val fade = (1 - frame.toDouble() / size).pow(4)
        (PEAK * tone * fade).toFloat()
    }
}
