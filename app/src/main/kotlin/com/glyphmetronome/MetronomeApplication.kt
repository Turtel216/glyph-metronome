package com.glyphmetronome

import android.app.Application
import android.os.Build
import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.glyphmetronome.di.AppContainer
import kotlinx.coroutines.launch

class MetronomeApplication : Application() {
    val container by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        Log.i(LOG_TAG, "Model ${Build.MODEL}")

        // Follow the whole app and not the activity, so rotation does not stop the sound or the lights.
        val app = ProcessLifecycleOwner.get()
        app.lifecycleScope.launch {
            app.repeatOnLifecycle(Lifecycle.State.STARTED) { container.runWhileVisible() }
        }
    }
}
