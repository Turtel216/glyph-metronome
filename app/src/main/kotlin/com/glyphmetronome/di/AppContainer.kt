package com.glyphmetronome.di

import android.content.Context
import android.util.Log
import com.glyphmetronome.LOG_TAG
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

    val glyphDriver: GlyphDriver = NothingGlyphDriver(context, scope)
    val lightTest = LightTest(glyphDriver, scope, glyphDispatcher) { Log.d(LOG_TAG, it) }

    /** Stays connected until cancelled, then turns the lights off before disconnecting. */
    suspend fun keepLightsConnected() {
        glyphDriver.connect()
        try {
            awaitCancellation()
        } finally {
            withContext(NonCancellable) {
                lightTest.stop()
                glyphDriver.disconnect()
            }
        }
    }
}
