package com.glyphmetronome.ui

import com.glyphmetronome.core.Tempo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DotMatrixTest {

    @Test
    fun `every tempo fills the same display`() {
        val sizes = Tempo.RANGE.map { bpm -> dotRows(bpm).map(String::length) }.distinct()

        assertEquals(listOf(List(7) { 17 }), sizes)
    }

    @Test
    fun `every tempo looks different`() {
        assertEquals(Tempo.RANGE.count(), Tempo.RANGE.map(::dotRows).distinct().size)
    }

    @Test
    fun `digits stand in order with a gap between them`() {
        val expected = listOf(
            "..#....###...###.",
            ".##...#...#.#...#",
            "..#.......#.#...#",
            "..#......#..#...#",
            "..#.....#...#...#",
            "..#....#....#...#",
            ".###..#####..###.",
        )

        assertEquals(expected, dotRows(120))
    }

    @Test
    fun `a short number stays on the right`() {
        assertTrue(dotRows(97).all { it.startsWith("......") })
        assertEquals(dotRows(197).map { it.drop(6) }, dotRows(97).map { it.drop(6) })
    }
}
