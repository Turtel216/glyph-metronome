package com.glyphmetronome.core

import kotlin.math.roundToLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit

/**
 * Writes clicks into audio buffers and places every beat by counting samples.
 */
class ClickRenderer(
    private val sampleRate: Int,
    private val sounds: ClickSounds = ClickSounds.generate(sampleRate),
    leadIn: Duration = 200.milliseconds,
) {
    private var position = 0L
    private var nextIndex = 0

    // Kept exact and rounded only when used, so the beats never drift.
    private var nextBeat = leadIn.toDouble(DurationUnit.SECONDS) * sampleRate

    private var click = FloatArray(0)
    private var clickPosition = 0

    /** Fills the whole buffer. A new tempo or accent applies to every beat that starts from now on. */
    fun render(buffer: FloatArray, tempo: Tempo, hasAccent: Boolean, listener: BeatListener) {
        var filled = 0
        while (filled < buffer.size) {
            if (position == nextBeat.roundToLong()) startBeat(tempo, hasAccent, listener)


            val untilNextBeat = nextBeat.roundToLong() - position
            val count = minOf(untilNextBeat, (buffer.size - filled).toLong()).toInt()
            writeClick(buffer, filled, count)
            filled += count
            position += count
        }
    }

    private fun startBeat(tempo: Tempo, hasAccent: Boolean, listener: BeatListener) {
        listener.onBeatRendered(nextIndex, position)
        click = sounds.forBeat(nextIndex, hasAccent)
        clickPosition = 0
        nextIndex = (nextIndex + 1) % BEATS_PER_BAR
        nextBeat += tempo.framesPerBeat(sampleRate)
    }

    /** Continues the current click where the last buffer ended, then fills the rest with silence. */
    private fun writeClick(
        buffer: FloatArray,
        start: Int,
        count: Int,
    ) {
        val audible = minOf(count, click.size - clickPosition)
        click.copyInto(buffer, start, clickPosition, clickPosition + audible)
        buffer.fill(0f, start + audible, start + count)
        clickPosition += audible
    }
}
