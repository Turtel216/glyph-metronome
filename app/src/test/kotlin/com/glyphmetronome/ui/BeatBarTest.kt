package com.glyphmetronome.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.glyphmetronome.core.BEATS_PER_BAR
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val BAR = "bar"

@RunWith(RobolectricTestRunner::class)
class BeatBarTest {

    @get:Rule
    val compose = createComposeRule()

    private var beat by mutableStateOf<Int?>(null)

    @Test
    fun `only the segment of the current beat is lit`() {
        compose.setContent { BeatBar({ beat }, Modifier.testTag(BAR).size(width = 56.dp, height = 400.dp)) }

        val beats = listOf(null) + (0 until BEATS_PER_BAR)

        assertEquals(
            beats.map { current -> List(BEATS_PER_BAR) { it == current } },
            beats.map { current -> beat = current; litSegments() },
        )
    }

    /** Looks at the middle of each segment, from top to bottom. */
    private fun litSegments(): List<Boolean> {
        val pixels = compose.onNodeWithTag(BAR).captureToImage().toPixelMap()

        return List(BEATS_PER_BAR) { index ->
            pixels[pixels.width / 2, pixels.height * (2 * index + 1) / (2 * BEATS_PER_BAR)] == PanelColors.lit
        }
    }
}
