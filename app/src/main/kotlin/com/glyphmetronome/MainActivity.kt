package com.glyphmetronome

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.glyphmetronome.di.AppContainer
import com.glyphmetronome.ui.LightTestScreen
import com.glyphmetronome.ui.MetronomeScreen
import com.glyphmetronome.ui.MetronomeTheme
import com.glyphmetronome.ui.MetronomeViewModel
import com.glyphmetronome.ui.SettingsSheet

class MainActivity : ComponentActivity() {

    private val container by lazy { (application as MetronomeApplication).container }

    private val viewModel: MetronomeViewModel by viewModels {
        viewModelFactory {
            initializer {
                MetronomeViewModel(container.metronome, container.settings, container.glyphDriver.status)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var showLightTest by rememberSaveable { mutableStateOf(false) }
            val savedScreens = rememberSaveableStateHolder()


            MetronomeTheme {
                if (showLightTest) {
                    BackHandler {
                        // Only one of them can use the lights at a time.
                        container.lightTest.cancel()
                        showLightTest = false
                    }
                    LightTest(container)
                } else {
                    // Coming back from the light test shows the settings again, just as they were left.
                    savedScreens.SaveableStateProvider("metronome") {
                        Metronome(viewModel, onOpenLightTest = { showLightTest = true })
                    }
                }
            }
        }
    }
}

@Composable
private fun Metronome(viewModel: MetronomeViewModel, onOpenLightTest: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentBeat = viewModel.currentBeat.collectAsStateWithLifecycle()
    var showSettings by rememberSaveable { mutableStateOf(false) }

    MetronomeScreen(
        state = state,
        currentBeat = { currentBeat.value },
        onTogglePlayback = viewModel::togglePlayback,
        onTempoChange = viewModel::setTempo,
        onTempoStep = viewModel::changeTempo,
        onTap = viewModel::tap,
        onOpenSettings = { showSettings = true },
    )
    state?.takeIf { showSettings }?.let {
        SettingsSheet(
            state = it,
            onLightsChange = viewModel::setLights,
            onAccentChange = viewModel::setAccent,
            onLightOffsetChange = viewModel::setLightOffset,
            onOpenLightTest = onOpenLightTest,
            onDismiss = { showSettings = false },
        )
    }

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
