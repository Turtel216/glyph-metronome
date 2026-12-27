package com.glyphmetronome.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TempoTest {
    @Test
    fun `both limits are allowed`() = assertEquals(listOf(30, 240), listOf(Tempo(30), Tempo(240)).map { it.bpm })

    @Test
    fun `values outside the range are rejected`() =
        listOf(-1, 0, 29, 241).forEach { bpm ->
            assertFailsWith<IllegalArgumentException> { Tempo(bpm) }
        }

    @Test
    fun `closest tempo stays within the range`() =
        assertEquals(
            listOf(30, 30, 97, 240, 240),
            listOf(Int.MIN_VALUE, 29, 97, 241, Int.MAX_VALUE).map { Tempo.closestTo(it).bpm },
        )

    @Test
    fun `a faster tempo has fewer frames per beat`() =
        assertEquals(
            listOf(96_000.0, 24_000.0, 12_000.0),
            listOf(30, 120, 240).map { Tempo(it).framesPerBeat(sampleRate = 48_000) },
        )
}
