package com.glyphmetronome.ui

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.glyphmetronome.R
import com.glyphmetronome.core.BEATS_PER_BAR
import com.glyphmetronome.core.Tempo
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private val TEMPO_RANGE = Tempo.RANGE.run { first.toFloat()..last.toFloat() }

@Composable
fun MetronomeScreen(
    state: MetronomeUiState?,
    currentBeat: () -> Int?,
    onTogglePlayback: () -> Unit,
    onTempoChange: (Int) -> Unit,
    onTempoStep: (Int) -> Unit,
    onTap: (Duration) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize()) {
        if (state == null) return@Surface

        Column(
            modifier = Modifier
                .then(if (state.isPlaying) Modifier.keepScreenOn() else Modifier)

                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TextButton(onClick = onOpenSettings, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.settings))
            }
            BeatDots(currentBeat)
            Text(stringResource(R.string.tempo, state.bpm), style = MaterialTheme.typography.displayLarge)
            TempoSlider(state.bpm, onTempoChange)
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                StepButton(stringResource(R.string.minus_one), stringResource(R.string.slower)) { onTempoStep(-1) }
                StepButton(stringResource(R.string.plus_one), stringResource(R.string.faster)) { onTempoStep(1) }
            }
            TapButton(onTap)
            Button(onClick = onTogglePlayback, modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)) {
                Text(stringResource(if (state.isPlaying) R.string.stop else R.string.start))
            }
        }
    }
}

/** One dot per light. Reads the beat only while drawing. */
@Composable
private fun BeatDots(currentBeat: () -> Int?) {
    val lit = MaterialTheme.colorScheme.primary
    val unlit = MaterialTheme.colorScheme.surfaceVariant

    Canvas(Modifier.size(width = 32.dp, height = 176.dp)) {
        val beat = currentBeat()
        val rowHeight = size.height / BEATS_PER_BAR
        repeat(BEATS_PER_BAR) { index ->
            drawCircle(
                color = if (index == beat) lit else unlit,
                radius = size.width / 2,
                center = Offset(center.x, rowHeight * (index + 0.5f)),
            )
        }
    }
}

@Composable
private fun TempoSlider(bpm: Int, onTempoChange: (Int) -> Unit) {
    val label = stringResource(R.string.tempo_label)
    val value = stringResource(R.string.tempo, bpm)

    Slider(
        value = bpm.toFloat(),
        onValueChange = { onTempoChange(it.roundToInt()) },
        valueRange = TEMPO_RANGE,
        modifier = Modifier.semantics {
            contentDescription = label
            stateDescription = value
        },
    )
}

@Composable
private fun StepButton(text: String, description: String, onClick: () -> Unit) =
    OutlinedButton(onClick = onClick, modifier = Modifier.heightIn(min = 56.dp)) {
        Text(text, Modifier.semantics { contentDescription = description })
    }

/** Counts a tap when the finger lands, because the time until it lifts differs from tap to tap. */
@Composable
private fun TapButton(onTap: (Duration) -> Unit) {
    val label = stringResource(R.string.tap_tempo)
    val currentOnTap by rememberUpdatedState(onTap)


    FilledTonalButton(
        onClick = {},
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            // Screen readers click without touching the button, so they need their own way in.
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = label
                onClick {
                    currentOnTap(SystemClock.uptimeMillis().milliseconds)
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    currentOnTap(down.uptimeMillis.milliseconds)
                }
            },
    ) {
        Text(label)
    }
}
