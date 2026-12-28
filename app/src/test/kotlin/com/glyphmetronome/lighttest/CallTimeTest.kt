package com.glyphmetronome.lighttest

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class CallTimesTest {
    @Test
    fun `no calls give no summary`() = assertNull(emptyList<Duration>().toCallTimes())

    @Test
    fun `one call is every value at once`() =
        assertEquals(
            CallTimes(1, 7.milliseconds, 7.milliseconds, 7.milliseconds),
            listOf(7.milliseconds).toCallTimes(),
        )

    @Test
    fun `order of the calls does not matter`() =
        assertEquals(
            CallTimes(100, 50.milliseconds, 95.milliseconds, 100.milliseconds),
            (100 downTo 1).map { it.milliseconds }.toCallTimes(),
        )
}
