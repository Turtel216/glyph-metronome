package com.glyphmetronome

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glyphmetronome.data.Settings
import com.glyphmetronome.di.AppContainer
import com.glyphmetronome.ui.LightTestScreen
import com.glyphmetronome.ui.MetronomeScreen
import com.glyphmetronome.ui.MetronomeTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as MetronomeApplication).container
        setContent {
            var showLightTest by rememberSaveable { mutableStateOf(false) }

            MetronomeTheme {
                if (showLightTest) {
                    BackHandler {
                        // Only one of them can use the lights at a time.
                        container.lightTest.cancel()
                        showLightTest = false
                    }
                    LightTest(container)
                } else {
                    Metronome(container, onOpenLightTest = { showLightTest = true })
                }
            }
        }
    }
}

@Composable
private fun Metronome(container: AppContainer, onOpenLightTest: () -> Unit) {
    val controller = container.metronome
    val settings by container.settings.settings.collectAsStateWithLifecycle(Settings())
    val isPlaying by controller.isPlaying.collectAsStateWithLifecycle()
    val underruns by controller.underruns.collectAsStateWithLifecycle()
    val glyphStatus by container.glyphDriver.status.collectAsStateWithLifecycle()

    MetronomeScreen(
        tempo = settings.tempo,
        isPlaying = isPlaying,
        underruns = underruns,
        glyphStatus = glyphStatus,
        lightOffset = settings.lightOffset,
        onStart = controller::start,
        onStop = controller::stop,
        onTempoChange = { tempo -> container.settings.update { it.copy(tempo = tempo) } },
        onLightOffsetChange = { offset ->
            container.settings.update { it.copy(lightOffset = offset.coerceIn(Settings.LIGHT_OFFSETS)) }
        },
        onOpenLightTest = onOpenLightTest,
    )
}

@Composable
private fun LightTest(container: AppContainer) {
    val status by container.glyphDriver.status.collectAsStateWithLifecycle()
    val state by container.lightTest.state.collectAsStateWithLifecycle()

    LightTestScreen(
        model = Build.MODEL,
        status = status,
        state = state,
        onToggle = container.lightTest::toggle,
    )
}
