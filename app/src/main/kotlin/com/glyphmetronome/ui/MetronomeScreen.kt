package com.glyphmetronome.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.glyphmetronome.R
import com.glyphmetronome.core.Tempo
import kotlin.time.Duration

private val MIN_TALL_HEIGHT = 576.dp
private val MIN_WIDE_HEIGHT = 320.dp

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
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (state == null) return@Surface

        AdaptiveLayout(
            modifier = Modifier
                .then(if (state.isPlaying) Modifier.keepScreenOn() else Modifier)
                .safeDrawingPadding(),
            panel = { TempoPanel(state.bpm, currentBeat, onOpenSettings, it) },
            controls = { Controls(state, onTogglePlayback, onTempoChange, onTempoStep, onTap, it) },
        )
    }
}

/**
 * Puts the controls below the panel, or next to it when the window is wider than tall.
 */
@Composable
private fun AdaptiveLayout(
    panel: @Composable (Modifier) -> Unit,
    controls: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) = BoxWithConstraints(modifier) {
    val scroll = Modifier.verticalScroll(rememberScrollState())

    if (maxWidth > maxHeight) {
        Row(
            modifier = scroll.height(maxOf(maxHeight, MIN_WIDE_HEIGHT)).padding(Spacing.medium),
            horizontalArrangement = Arrangement.spacedBy(Spacing.large),
            verticalAlignment = Alignment.Bottom,
        ) {
            panel(Modifier.weight(1f).fillMaxHeight())
            controls(Modifier.weight(1f))
        }
    } else {
        Column(
            modifier = scroll.height(maxOf(maxHeight, MIN_TALL_HEIGHT)).padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.large),
        ) {
            panel(Modifier.weight(1f).fillMaxWidth())
            controls(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Controls(
    state: MetronomeUiState,
    onTogglePlayback: () -> Unit,
    onTempoChange: (Int) -> Unit,
    onTempoStep: (Int) -> Unit,
    onTap: (Duration) -> Unit,
    modifier: Modifier = Modifier,
) = Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
    RulerSlider(
        value = state.bpm,
        range = Tempo.RANGE,
        longTickEvery = 30,
        label = stringResource(R.string.tempo_label),
        valueLabel = stringResource(R.string.tempo, state.bpm),
        onValueChange = onTempoChange,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small)) {
        StepButton(stringResource(R.string.minus_one), stringResource(R.string.slower), Modifier.weight(1f)) {
            onTempoStep(-1)
        }
        TapButton(onTap, Modifier.weight(2f))
        StepButton(stringResource(R.string.plus_one), stringResource(R.string.faster), Modifier.weight(1f)) {
            onTempoStep(1)
        }
    }
    PlaybackButton(state.isPlaying, onTogglePlayback)
}

@Composable
private fun StepButton(text: String, description: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    DeviceButton(onClick, modifier) {
        Text(
            text = text,
            modifier = Modifier.semantics { contentDescription = description },
            style = MaterialTheme.typography.titleLarge,
        )
    }

@Composable
private fun PlaybackButton(isPlaying: Boolean, onToggle: () -> Unit) = DeviceButton(
    onClick = onToggle,
    modifier = Modifier.fillMaxWidth(),
    height = ControlHeight.mainButton,
    color = MaterialTheme.colorScheme.run { if (isPlaying) primary else tertiary },
) {
    Icon(
        painter = painterResource(if (isPlaying) R.drawable.ic_stop else R.drawable.ic_play),
        contentDescription = null,
        modifier = Modifier.padding(end = Spacing.small),
    )
    Text(
        text = stringResource(if (isPlaying) R.string.stop else R.string.start),
        style = MaterialTheme.typography.titleLarge,
    )
}
