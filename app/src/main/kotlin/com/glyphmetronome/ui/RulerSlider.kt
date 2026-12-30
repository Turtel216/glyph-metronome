package com.glyphmetronome.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val TICK_DISTANCE = 10

private val TICK_WIDTH = 2.dp
private val LONG_TICK = 32.dp
private val SHORT_TICK = 16.dp
private val MARKER_WIDTH = 4.dp

/**
 * A slider that looks like a ruler with a marker on it. There is a tick every 10 values.
 *
 * [step] is the smallest change it reports, and [longTickEvery] says which values get a longer tick.
 */
@Composable
internal fun RulerSlider(
    value: Int,
    range: IntRange,
    longTickEvery: Int,
    label: String,
    valueLabel: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1,
) {
    val state = remember(range) {
        SliderState(value.toFloat(), trackRange = range.first.toFloat()..range.last.toFloat())
    }
    state.value = value.toFloat()

    Column(modifier) {
        Slider(
            state = state,
            onValueChange = { onValueChange((it / step).roundToInt() * step) },
            modifier = Modifier.semantics {
                contentDescription = label
                stateDescription = valueLabel
            },
            thumb = { Marker() },
            track = { Ticks(value, range, longTickEvery) },
        )
        RangeLabels(range)
    }
}

@Composable
private fun Marker() = Spacer(
    Modifier
        .size(MARKER_WIDTH, ControlHeight.row)
        .background(MaterialTheme.colorScheme.tertiary, CircleShape),
)

@Composable
private fun Ticks(value: Int, range: IntRange, longTickEvery: Int) {
    val passed = MaterialTheme.colorScheme.onSurface
    val ahead = MaterialTheme.colorScheme.outlineVariant

    Canvas(Modifier.fillMaxWidth().height(LONG_TICK)) {
        (range step TICK_DISTANCE).forEach { tick ->
            val x = size.width * (tick - range.first) / (range.last - range.first)
            val length = (if (tick % longTickEvery == 0) LONG_TICK else SHORT_TICK).toPx()
            drawLine(
                color = if (tick <= value) passed else ahead,
                start = Offset(x, center.y - length / 2),
                end = Offset(x, center.y + length / 2),
                strokeWidth = TICK_WIDTH.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun RangeLabels(range: IntRange) = Row(
    modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
    horizontalArrangement = Arrangement.SpaceBetween,
) {
    listOf(range.first, range.last).forEach {
        Text(
            text = it.toString(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}
