package com.glyphmetronome.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.glyphmetronome.R
import com.glyphmetronome.data.Settings

private const val OFFSET_STEP_MS = 5

private val OFFSET_RANGE = Settings.LIGHT_OFFSETS.run {
    start.inWholeMilliseconds.toInt()..endInclusive.inWholeMilliseconds.toInt()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    state: MetronomeUiState,
    onLightsChange: (Boolean) -> Unit,
    onAccentChange: (Boolean) -> Unit,
    onLightOffsetChange: (Int) -> Unit,
    onOpenLightTest: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        SettingsContent(state, onLightsChange, onAccentChange, onLightOffsetChange, onOpenLightTest)
    }
}

/** Kept apart from the sheet, so it can be previewed without one. */
@Composable
internal fun SettingsContent(
    state: MetronomeUiState,
    onLightsChange: (Boolean) -> Unit,
    onAccentChange: (Boolean) -> Unit,
    onLightOffsetChange: (Int) -> Unit,
    onOpenLightTest: () -> Unit,
) = Column(
    modifier = Modifier
        .verticalScroll(rememberScrollState())
        .padding(start = Spacing.medium, end = Spacing.medium, bottom = Spacing.medium),
    verticalArrangement = Arrangement.spacedBy(Spacing.medium),
) {
    Text(

        text = stringResource(R.string.settings),
        modifier = Modifier.padding(horizontal = Spacing.medium).semantics { heading() },
        style = MaterialTheme.typography.headlineSmall,
    )
    Group {
        SwitchRow(stringResource(R.string.accent), state.accentEnabled, onAccentChange)
    }
    Group {
        SwitchRow(
            label = stringResource(R.string.use_lights),
            isChecked = state.lightsEnabled,
            onChange = onLightsChange,
            details = stringResource(R.string.lights, stringResource(state.glyphStatus.label)),
        )
        LightOffset(state.lightOffsetMs, onLightOffsetChange)
    }
    DeviceButton(
        onClick = onOpenLightTest,
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.isPlaying,
        height = ControlHeight.row,
    ) {
        Text(stringResource(R.string.open_light_test), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) = Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surfaceContainer,
) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.medium, vertical = Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        content = content,
    )
}

/** The whole row is one control. */
@Composable
private fun SwitchRow(label: String, isChecked: Boolean, onChange: (Boolean) -> Unit, details: String? = null) =
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isChecked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = ControlHeight.row),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            details?.let { HelpText(it) }
        }
        Switch(checked = isChecked, onCheckedChange = null)
    }

@Composable
private fun LightOffset(milliseconds: Int, onChange: (Int) -> Unit) {
    val label = stringResource(R.string.light_offset)
    val value = stringResource(R.string.milliseconds, milliseconds)

    Column(
        modifier = Modifier.padding(bottom = Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {

            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
        RulerSlider(
            value = milliseconds,
            range = OFFSET_RANGE,
            longTickEvery = 50,
            label = label,
            valueLabel = value,
            onValueChange = onChange,
            step = OFFSET_STEP_MS,
        )
        HelpText(stringResource(R.string.light_offset_help))
    }
}

@Composable
private fun HelpText(text: String) = Text(
    text = text,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    style = MaterialTheme.typography.bodyMedium,
)
