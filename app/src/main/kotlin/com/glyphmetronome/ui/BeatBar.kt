package com.glyphmetronome.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.glyphmetronome.core.BEATS_PER_BAR

/** One segment per light, stacked like on the phone.*/
@Composable
internal fun BeatBar(currentBeat: () -> Int?, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val beat = currentBeat()
        val gap = Spacing.small.toPx()
        val segment = Size(size.width, (size.height - gap * (BEATS_PER_BAR - 1)) / BEATS_PER_BAR)

        repeat(BEATS_PER_BAR) { index ->
            drawRoundRect(
                color = if (index == beat) PanelColors.lit else PanelColors.unlit,
                topLeft = Offset(0f, index * (segment.height + gap)),
                size = segment,
                cornerRadius = CornerRadius(gap),
            )
        }
    }
}
