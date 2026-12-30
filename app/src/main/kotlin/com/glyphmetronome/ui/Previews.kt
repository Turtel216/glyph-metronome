package com.glyphmetronome.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.glyphmetronome.glyph.GlyphStatus
import com.glyphmetronome.lighttest.LightPhase
import com.glyphmetronome.lighttest.LightTestState

private const val TALL = "spec:width=411dp,height=891dp,dpi=420"
private const val WIDE = "spec:width=891dp,height=411dp,dpi=420"
private const val SPLIT = "spec:width=411dp,height=420dp,dpi=420"

private val stopped = MetronomeUiState(
    bpm = 97,
    isPlaying = false,
    lightsEnabled = true,
    accentEnabled = false,
    lightOffsetMs = 35,
    glyphStatus = GlyphStatus.Ready,
)

private val playing = stopped.copy(bpm = 120, isPlaying = true)

@Preview(device = TALL, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun StoppedDark() = ScreenPreview(stopped)

@Preview(device = TALL)
@Composable
private fun PlayingLight() = ScreenPreview(playing, beat = 1)

@Preview(device = WIDE, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun PlayingWide() = ScreenPreview(playing, beat = 0)

@Preview(device = TALL, fontScale = 2f, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun LargeText() = ScreenPreview(playing, beat = 3)

@Preview(device = SPLIT)
@Composable
private fun SplitScreen() = ScreenPreview(stopped)

@Preview(widthDp = 411)
@Composable
private fun SettingsLight() = SettingsPreview(stopped)

@Preview(widthDp = 411, uiMode = UI_MODE_NIGHT_YES)
@Composable
private fun SettingsDark() = SettingsPreview(playing)

@Preview(device = TALL)
@Composable
private fun LightTest() = MetronomeTheme {
    LightTestScreen(
        model = "A009P",
        status = GlyphStatus.Ready,
        state = LightTestState(phase = LightPhase.Order, levels = listOf(0, 4000, 0, 0)),
        onToggle = {},
    )
}

@Composable
private fun ScreenPreview(state: MetronomeUiState, beat: Int? = null) = MetronomeTheme {
    MetronomeScreen(
        state = state,
        currentBeat = { beat },
        onTogglePlayback = {},
        onTempoChange = {},
        onTempoStep = {},
        onTap = {},
        onOpenSettings = {},
    )
}

@Composable
private fun SettingsPreview(state: MetronomeUiState) = MetronomeTheme {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        SettingsContent(
            state = state,
            onLightsChange = {},
            onAccentChange = {},
            onLightOffsetChange = {},
            onOpenLightTest = {},
        )
    }
}
