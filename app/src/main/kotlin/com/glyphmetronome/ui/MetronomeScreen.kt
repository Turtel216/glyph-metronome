package com.glyphmetronome.ui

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

@Composable
fun MetronomeScreen(
    tempo: Tempo,
    isPlaying: Boolean,
    underruns: Underruns?,
    onStart: () -> Unit,
    onStop: () -> Unit,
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
            Button(onClick = if (isPlaying) onStop else onStart) {
                Text(stringResource(if (isPlaying) R.string.stop else R.string.start))
            }
            underruns?.let { Text(stringResource(R.string.underruns, it.whileStarting, it.afterwards)) }
            TextButton(onClick = onOpenLightTest, enabled = !isPlaying) {
                Text(stringResource(R.string.open_light_test))
            }
        }
    }
}
