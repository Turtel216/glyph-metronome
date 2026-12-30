package com.glyphmetronome.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.glyphmetronome.R

private val BEAT_BAR_WIDTH = 56.dp

/** Shows the beat and the tempo. */
@Composable
internal fun TempoPanel(
    bpm: Int,
    currentBeat: () -> Int?,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) = Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.extraLarge,
    color = PanelColors.background,
) {
    Row(
        modifier = Modifier.padding(Spacing.large),
        horizontalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
        BeatBar(currentBeat, Modifier.width(BEAT_BAR_WIDTH).fillMaxHeight())
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.End,
        ) {
            SettingsButton(onOpenSettings)
            TempoNumber(bpm)
        }
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit) = FilledIconButton(
    onClick = onClick,
    modifier = Modifier.size(ControlHeight.icon),
    colors = IconButtonDefaults.filledIconButtonColors(
        containerColor = PanelColors.unlit,
        contentColor = PanelColors.lit,
    ),
) {
    Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings))
}

@Composable
private fun TempoNumber(bpm: Int) {
    val description = stringResource(R.string.tempo, bpm)

    Column(
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        horizontalAlignment = Alignment.End,
    ) {
        DotMatrixNumber(bpm, Modifier.fillMaxWidth())
        Text(
            text = stringResource(R.string.bpm),
            color = PanelColors.label,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
