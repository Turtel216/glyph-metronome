package com.glyphmetronome.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.glyphmetronome.R
import com.glyphmetronome.audio.Underruns
import com.glyphmetronome.core.Tempo
import com.glyphmetronome.glyph.GlyphStatus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private val TEMPO_CHOICES = listOf(60, 120, 240).map(::Tempo)
private val OFFSET_STEP = 5.milliseconds


@Composable
fun MetronomeScreen(
    tempo: Tempo,
    isPlaying: Boolean,
    underruns: Underruns?,
    glyphStatus: GlyphStatus,
    lightOffset: Duration,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onTempoChange: (Tempo) -> Unit,
    onLightOffsetChange: (Duration) -> Unit,

    onOpenLightTest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .then(if (isPlaying) Modifier.keepScreenOn() else Modifier)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.tempo, tempo.bpm), style = MaterialTheme.typography.displaySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TEMPO_CHOICES.forEach { choice ->
                    FilterChip(
                        selected = choice == tempo,
                        onClick = { onTempoChange(choice) },
                        label = { Text(stringResource(R.string.tempo, choice.bpm)) },
                    )
                }
            }
            Button(onClick = if (isPlaying) onStop else onStart) {
                Text(stringResource(if (isPlaying) R.string.stop else R.string.start))
            }
            Text(stringResource(R.string.lights, stringResource(glyphStatus.label)))
            Text(stringResource(R.string.light_offset, lightOffset.inWholeMilliseconds))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onLightOffsetChange(lightOffset - OFFSET_STEP) }) {
                    Text(stringResource(R.string.lights_earlier))
                }
                OutlinedButton(onClick = { onLightOffsetChange(lightOffset + OFFSET_STEP) }) {
                    Text(stringResource(R.string.lights_later))
                }
            }
            underruns?.let { Text(stringResource(R.string.underruns, it.whileStarting, it.afterwards)) }
            TextButton(onClick = onOpenLightTest, enabled = !isPlaying) {
                Text(stringResource(R.string.open_light_test))
            }
        }
    }
}
