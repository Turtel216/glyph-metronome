package com.glyphmetronome.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.glyphmetronome.R
import com.glyphmetronome.data.Settings
import kotlin.math.roundToInt

private const val OFFSET_STEP_MS = 5

private val OFFSET_RANGE = Settings.LIGHT_OFFSETS.run {
    start.inWholeMilliseconds.toFloat()..endInclusive.inWholeMilliseconds.toFloat()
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
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SwitchRow(stringResource(R.string.use_lights), state.lightsEnabled, onLightsChange)
            Text(
                stringResource(R.string.lights, stringResource(state.glyphStatus.label)),
                style = MaterialTheme.typography.bodyMedium,
            )
            SwitchRow(stringResource(R.string.accent), state.accentEnabled, onAccentChange)
            LightOffset(state.lightOffsetMs, onLightOffsetChange)
            TextButton(onClick = onOpenLightTest, enabled = !state.isPlaying) {
                Text(stringResource(R.string.open_light_test))
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, isChecked: Boolean, onChange: (Boolean) -> Unit) =
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = isChecked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 56.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label)
        Switch(checked = isChecked, onCheckedChange = null)
    }

@Composable
private fun LightOffset(milliseconds: Int, onChange: (Int) -> Unit) {
    val label = stringResource(R.string.light_offset_label)
    val value = stringResource(R.string.milliseconds, milliseconds)

    Text(stringResource(R.string.light_offset, milliseconds))
    Slider(
        value = milliseconds.toFloat(),
        onValueChange = { onChange((it / OFFSET_STEP_MS).roundToInt() * OFFSET_STEP_MS) },
        valueRange = OFFSET_RANGE,
        modifier = Modifier.semantics {
            contentDescription = label
            stateDescription = value
        },
    )
    Text(stringResource(R.string.light_offset_help), style = MaterialTheme.typography.bodyMedium)
}
