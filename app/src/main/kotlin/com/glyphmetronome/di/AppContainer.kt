package com.glyphmetronome.di

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import android.os.Process
import com.glyphmetronome.LOG_TAG
import com.glyphmetronome.audio.AndroidAudioAccess
import com.glyphmetronome.audio.AudioTrackClickPlayer
import com.glyphmetronome.audio.BeatDispatcher
import com.glyphmetronome.audio.MetronomeController
import com.glyphmetronome.audio.PlaybackSettings
import com.glyphmetronome.data.Settings
import com.glyphmetronome.data.SettingsRepository
import com.glyphmetronome.data.StoredSettingsRepository
import com.glyphmetronome.data.settingsStore
import com.glyphmetronome.glyph.GlyphBeatOutput
import com.glyphmetronome.glyph.GlyphDriver
import com.glyphmetronome.glyph.NothingGlyphDriver
import com.glyphmetronome.glyph.TimedGlyphDriver
import com.glyphmetronome.lighttest.LightTest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

class AppContainer(
    context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // A scheduled executor waits on its own thread, so the lights do not depend on another one.
    private val glyphDispatcher =
        Executors.newSingleThreadScheduledExecutor { work ->
            Thread({
                Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY)
                work.run()
            }, "glyph")
        }.asCoroutineDispatcher()


    val glyphDriver: GlyphDriver = NothingGlyphDriver(context, scope)

    val settings: SettingsRepository =
        StoredSettingsRepository(context.settingsStore, scope) { Log.w(LOG_TAG, it) }

    private val hasAccent = setting { it.hasAccent }


    val metronome = MetronomeController(
        player = AudioTrackClickPlayer(),
        dispatcher = BeatDispatcher(
            output = GlyphBeatOutput(
                driver = glyphDriver.timedIn(context),
                isEnabled = setting { it.hasLights },
                hasAccent = hasAccent,
                scope = scope,
                glyphDispatcher = glyphDispatcher,
            ),
            thread = glyphDispatcher,
            log = { Log.w(LOG_TAG, it) },
        ),
        audioAccess = AndroidAudioAccess(context),
        settings = PlaybackSettings(
            tempo = setting { it.tempo },
            hasAccent = hasAccent,
            lightOffset = setting { it.lightOffset },
        ),
        scope = scope,
        log = { Log.i(LOG_TAG, it) },
    )

    val lightTest = LightTest(glyphDriver, scope, glyphDispatcher) { Log.d(LOG_TAG, it) }

    /** Keeps the lights connected until cancelled, then stops the sound and turns the lights off. */
    suspend fun runWhileVisible() {
        glyphDriver.connect()
        try {
            awaitCancellation()
        } finally {
            withContext(NonCancellable) {
                metronome.stopAndWait()
                lightTest.stop()
                glyphDriver.disconnect()
            }
        }
    }

    /** Follows one setting, and has its default until the saved settings are read. */
    private fun <T> setting(select: (Settings) -> T): StateFlow<T> =
        settings.settings.map(select).stateIn(scope, SharingStarted.Eagerly, select(Settings()))
}

/** Measures the light calls in debug builds only. */
private fun GlyphDriver.timedIn(context: Context): GlyphDriver {
    val isDebuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    return if (isDebuggable) TimedGlyphDriver(this) { Log.d(LOG_TAG, it) } else this
}

