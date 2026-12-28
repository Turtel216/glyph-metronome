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
    val tempo by controller.tempo.collectAsStateWithLifecycle()
    val isPlaying by controller.isPlaying.collectAsStateWithLifecycle()
    val underruns by controller.underruns.collectAsStateWithLifecycle()
    val lightOffset by controller.lightOffset.collectAsStateWithLifecycle()
    val glyphStatus by container.glyphDriver.status.collectAsStateWithLifecycle()

    MetronomeScreen(
        tempo = tempo,
        isPlaying = isPlaying,
        underruns = underruns,
        glyphStatus = glyphStatus,
        lightOffset = lightOffset,
        onStart = controller::start,
        onStop = controller::stop,
        onTempoChange = controller::setTempo,
        onLightOffsetChange = controller::setLightOffset,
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
