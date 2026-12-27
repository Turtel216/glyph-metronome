package com.glyphmetronome.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BeatClockTest {
    private val clock = BeatClock(sampleRate = 48_000)

    @Test
    fun `there is no time before the first timestamp`() = assertNull(clock.nanoTimeOf(0))

    @Test
    fun `frames around the tiemstamp are placed by the sample rate`() {
        clock.update(frame = 48_000, nanoTime = 5_000_000_000)

        assertEquals(
            listOf(4_000_000_000, 4_990_000_000, 5_000_000_000, 5_010_000_000, 6_000_000_000),
            listOf(0L, 47_520L, 48_000L, 48_480L, 96_000L).map(clock::nanoTimeOf),
        )
    }

    @Test
    fun `the latest timestamp wins`() {
        clock.update(frame = 0, nanoTime = 1_000_000_000)
        clock.update(frame = 48_000, nanoTime = 2_000_500_000)

        assertEquals(3_000_500_000, clock.nanoTimeOf(96_000))
    }

    @Test
    fun `a reset forgets the old timestamp`() {
        clock.update(frame = 48_000, nanoTime = 5_000_000_000)
        clock.reset()
        assertNull(clock.nanoTimeOf(48_000))

        clock.update(frame = 48_000, nanoTime = 7_000_000_000)
        assertEquals(8_000_000_000, clock.nanoTimeOf(96_000))
    }
}
