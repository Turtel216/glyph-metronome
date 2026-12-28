package com.glyphmetronome.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glyphmetronome.R
import com.glyphmetronome.glyph.GlyphStatus
import com.glyphmetronome.glyph.GlyphStatus.Reason
import com.glyphmetronome.lighttest.CallTimes
import com.glyphmetronome.lighttest.LightPhase
import com.glyphmetronome.lighttest.LightTestState
import kotlin.time.Duration
import kotlin.time.DurationUnit

@Composable
fun LightTestScreen(
    model: String,
    status: GlyphStatus,
    state: LightTestState,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRunning = state.phase != null

    Surface(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .then(if (isRunning) Modifier.keepScreenOn() else Modifier)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.model, model))
            Text(stringResource(R.string.lights, stringResource(status.label)))
            Button(onClick = onToggle, enabled = isRunning || status == GlyphStatus.Ready) {
                Text(stringResource(if (isRunning) R.string.stop else R.string.start_light_test))
            }
            state.phase?.let { phase ->
                Text(stringResource(phase.label), style = MaterialTheme.typography.headlineSmall)
                Text(state.levels.joinToString("\n"), style = MaterialTheme.typography.displaySmall)
            }
            state.callTimes?.let { Text(it.label()) }
        }
    }
}

@Composable
private fun CallTimes.label() = stringResource(
    R.string.call_times,
    count,
    median.inMilliseconds(),
    slowest5Percent.inMilliseconds(),
    max.inMilliseconds(),
)

private fun Duration.inMilliseconds() = toString(DurationUnit.MILLISECONDS, decimals = 2)

@get:StringRes
private val GlyphStatus.label: Int
    get() = when (this) {
        GlyphStatus.Connecting -> R.string.status_connecting
        GlyphStatus.Ready -> R.string.status_ready
        is GlyphStatus.Unavailable -> when (reason) {
            Reason.WrongDevice -> R.string.status_wrong_device
            Reason.TimedOut -> R.string.status_timed_out
            Reason.Rejected -> R.string.status_rejected
            Reason.Failed -> R.string.status_failed
        }
    }

@get:StringRes
private val LightPhase.label: Int
    get() = when (this) {
        LightPhase.GetReady -> R.string.phase_get_ready
        LightPhase.Order -> R.string.phase_order
        LightPhase.Accent -> R.string.phase_accent
        LightPhase.Compare -> R.string.phase_compare
        LightPhase.Ramp -> R.string.phase_ramp
        LightPhase.Fast -> R.string.phase_fast
    }
