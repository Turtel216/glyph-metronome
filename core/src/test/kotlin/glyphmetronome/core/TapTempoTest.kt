package com.glyphmetronome.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds

class TapTempoTest {
    @Test
    fun `one tap is not enough`() {
        assertNull(TapTempo().tempo)
        assertNull(tempoOf(0))
    }

    @Test
    fun `two taps give a tempo`() = assertEquals(Tempo(120), tempoOf(0, 500))

    @Test
    fun `uneven taps are averaged`() = assertEquals(Tempo(120), tempoOf(0, 480, 1020, 1490, 2000))

    @Test
    fun `a long pause starts a new measurement`() {
        assertNull(tempoOf(0, 500, 1000, 6000))
        assertEquals(Tempo(200), tempoOf(0, 500, 1000, 6000, 6300))
    }

    @Test
    fun `old taps are forgotten`() = assertEquals(Tempo(120), tempoOf(0, 1000, 2000, 3000, 3500, 4000, 4500, 5000))

    @Test
    fun `results stay within the tempo range`() {
        assertEquals(Tempo(30), tempoOf(0, 2400))
        assertEquals(Tempo(240), tempoOf(0, 100))
        assertEquals(Tempo(240), tempoOf(0, 0))
    }

    @Test
    fun `a tap changes only the new measuerment`() {
        val first = TapTempo().tap(0.milliseconds)

        assertEquals(Tempo(120), first.tap(500.milliseconds).tempo)
        assertEquals(Tempo(60), first.tap(1000.milliseconds).tempo)
    }

    private fun tempoOf(vararg tapsInMilliseconds: Int): Tempo? =
        tapsInMilliseconds.fold(TapTempo()) { measurement, tap -> measurement.tap(tap.milliseconds) }.tempo
}
