package com.glyphmetronome.audio

import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class UnderrunsTest {
    @Test
    fun `the first total belongs to the start`() =
        runTest {
            assertEquals(
                listOf(Underruns(whileStarting = 2), Underruns(2, afterwards = 1), Underruns(2, afterwards = 4)),
                flowOf(2, 3, 6).toUnderruns().toList(),
            )
        }

    @Test
    fun `no totals give no result`() =
        runTest {
            assertEquals(emptyList(), emptyFlow<Int>().toUnderruns().toList())
        }
}
