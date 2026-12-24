package com.glyphmetronome.glyph

import android.content.ComponentName
import android.content.Context
import android.util.Log
import com.glyphmetronome.LOG_TAG
import com.glyphmetronome.glyph.GlyphStatus.Connecting
import com.glyphmetronome.glyph.GlyphStatus.Ready
import com.glyphmetronome.glyph.GlyphStatus.Reason
import com.glyphmetronome.glyph.GlyphStatus.Unavailable
import com.nothing.ketchum.Common
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphManager
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private val CONNECT_TIMEOUT = 3.seconds

class NothingGlyphDriver(
    context: Context,
    private val scope: CoroutineScope,
) : GlyphDriver {

    private val manager = GlyphManager.getInstance(context.applicationContext)
    private val _status = MutableStateFlow<GlyphStatus>(Connecting)
    private var timeout: Job? = null

    override val status: StateFlow<GlyphStatus> = _status.asStateFlow()

    private val callback = object : GlyphManager.Callback {
        override fun onServiceConnected(name: ComponentName?) {
            val registered = manager.register(Glyph.DEVICE_25131)
            _status.value = if (registered) Ready else Unavailable(Reason.Rejected)
        }

        // The SDK has already dropped the service here, so closing the session would throw.
        override fun onServiceDisconnected(name: ComponentName?) {
            _status.value = Unavailable(Reason.Failed)
        }
    }

    override fun connect() {
        if (!Common.is25131()) {
            _status.value = Unavailable(Reason.WrongDevice)
            return
        }
        _status.value = Connecting
        attempt("connect") { manager.init(callback) }
        // The SDK does not report a failed connection, so we give up after a while.
        timeout = scope.launch {
            delay(CONNECT_TIMEOUT)
            _status.compareAndSet(Connecting, Unavailable(Reason.TimedOut))
        }
    }

    override fun openSession() = attempt("open session") { manager.openSession() }

    override fun write(levels: IntArray) = attempt("write") { manager.setFrameColors(levels) }

    override fun closeSession() = attempt("close session") { manager.closeSession() }

    override fun disconnect() {
        if (!Common.is25131()) return
        timeout?.cancel()
        attempt("disconnect") { manager.unInit() }
    }

    // The SDK throws its own checked exception and also passes on exceptions from the service.
    private inline fun attempt(action: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            Log.w(LOG_TAG, "Glyph $action failed", e)
            _status.value = Unavailable(Reason.Failed)
        }
    }
}
