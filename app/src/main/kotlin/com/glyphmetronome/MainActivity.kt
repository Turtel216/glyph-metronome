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
import com.glyphmetronome.audio.MetronomeController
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
                    BackHandler { showLightTest = false }
                    LightTest(container)
                } else {
                    Metronome(container.metronome, onOpenLightTest = { showLightTest = true })
                }
            }
        }
    }
}

@Composable
private fun Metronome(controller: MetronomeController, onOpenLightTest: () -> Unit) {
    val tempo by controller.tempo.collectAsStateWithLifecycle()
    val isPlaying by controller.isPlaying.collectAsStateWithLifecycle()
    val underruns by controller.underruns.collectAsStateWithLifecycle()

    MetronomeScreen(
        tempo = tempo,
        isPlaying = isPlaying,
        underruns = underruns,
        onStart = controller::start,
        onStop = controller::stop,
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

