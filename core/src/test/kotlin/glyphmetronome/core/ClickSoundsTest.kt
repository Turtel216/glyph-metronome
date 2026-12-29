package com.glyphmetronome.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val SAMPLE_RATE = 48_000

class ClickSoundsTest {
    private val sounds = ClickSounds.generate(SAMPLE_RATE)
    private val clicks = List(BEATS_PER_BAR) { sounds.forBeat(it, hasAccent = true).toList() }

    @Test
    fun `only the first beat sounds different`() {
        assertTrue(clicks[0] != clicks[1])
        assertEquals(1, clicks.drop(1).distinct().size)
    }

    @Test
    fun `the first beat has the highest pitch`() = assertTrue(clicks[0].signChanges() > clicks[1].signChanges())

    @Test
    fun `samples are loud enough and never clip`() =
        clicks.forEach { click -> assertTrue(click.maxOf { abs(it) } in 0.5f..1f) }

    @Test
    fun `clicks fade to silence`() = clicks.forEach { click -> assertTrue(abs(click.last()) < 0.001f) }

    @Test
    fun `clicks end before the next beat at the fastest tempo`() =
        clicks.forEach { click -> assertTrue(click.size < Tempo(240).framesPerBeat(SAMPLE_RATE)) }

    @Test
    fun `every beat sounds the same without the accent`() =
        repeat(BEATS_PER_BAR) { assertEquals(clicks[1], sounds.forBeat(it, hasAccent = false).toList()) }


    private fun List<Float>.signChanges() = zipWithNext().count { (a, b) -> (a < 0) != (b < 0) }
}
