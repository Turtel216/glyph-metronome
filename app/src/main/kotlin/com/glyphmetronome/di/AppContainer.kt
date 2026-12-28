package com.glyphmetronome.di

import android.content.Context
import android.util.Log
import com.glyphmetronome.LOG_TAG
import com.glyphmetronome.audio.AudioTrackClickPlayer
import com.glyphmetronome.audio.MetronomeController
import com.glyphmetronome.glyph.GlyphDriver
import com.glyphmetronome.glyph.NothingGlyphDriver
import com.glyphmetronome.lighttest.LightTest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

class AppContainer(
    context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val glyphDispatcher =
        Executors.newSingleThreadExecutor { Thread(it, "glyph") }.asCoroutineDispatcher()

    val metronome = MetronomeController(AudioTrackClickPlayer(), scope) { Log.i(LOG_TAG, it) }

    val glyphDriver: GlyphDriver = NothingGlyphDriver(context, scope)
    val lightTest = LightTest(glyphDriver, scope, glyphDispatcher) { Log.d(LOG_TAG, it) }

    /** Keeps the lights connected until cancelled, then stops the sound and turns the lights off. */
    suspend fun runWhileVisible() {
        glyphDriver.connect()
        try {
            awaitCancellation()
        } finally {
            metronome.stop()
            withContext(NonCancellable) {
                lightTest.stop()
                glyphDriver.disconnect()
            }
        }
    }
}
