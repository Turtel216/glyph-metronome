package com.glyphmetronome.lighttest

import com.glyphmetronome.glyph.LIGHT_COUNT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration

class LightPhaseTest {
    private val allFrames = LightPhase.entries.flatMap { it.frames }

    @Test
    fun `every frame sets all lights within the known range`() =
        assertTrue(allFrames.all { frame -> frame.levels.size == LIGHT_COUNT && frame.levels.all { it in 0..4095 } })

    @Test
    fun `every frame lasts for some time`() = assertTrue(allFrames.all { it.duration > Duration.ZERO })

    @Test
    fun `every phase ends in the dark`() =
        assertTrue(
            LightPhase.entries.all { phase ->
                phase.frames
                    .last()
                    .levels
                    .all { it == 0 }
            },
        )

    @Test
    fun `order goes from top to bottom`() = assertEquals(List(3) { listOf(0, 1, 2, 3) }.flatten(), LightPhase.Order.litLights())

    @Test
    fun `only the first beat is bright`() =
        listOf(LightPhase.Accent, LightPhase.Fast).forEach { phase ->
            assertEquals(List(8) { listOf(4000, 1500, 1500, 1500) }.flatten(), phase.litFrames().map { it.max() })
        }

    @Test
    fun `ramp only gets brighter`() {
        val levels = LightPhase.Ramp.litFrames().map { it.first() }
        assertEquals(levels.distinct().sorted(), levels)
    }

    private fun LightPhase.litFrames() = frames.map { it.levels }.filter { levels -> levels.any { it > 0 } }

    private fun LightPhase.litLights() = litFrames().map { levels -> levels.indexOfFirst { it > 0 } }
}
