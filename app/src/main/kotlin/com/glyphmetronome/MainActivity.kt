package com.glyphmetronome

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.glyphmetronome.ui.LightTestScreen
import com.glyphmetronome.ui.MetronomeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as MetronomeApplication).container
        setContent {
            val status by container.glyphDriver.status.collectAsStateWithLifecycle()
            val state by container.lightTest.state.collectAsStateWithLifecycle()

            MetronomeTheme {
                LightTestScreen(
                    model = Build.MODEL,
                    status = status,
                    state = state,
                    onToggle = container.lightTest::toggle,
                )
            }
        }
    }
}
