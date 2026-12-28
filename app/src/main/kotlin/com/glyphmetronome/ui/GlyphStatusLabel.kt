package com.glyphmetronome.ui

import androidx.annotation.StringRes
import com.glyphmetronome.R
import com.glyphmetronome.glyph.GlyphStatus
import com.glyphmetronome.glyph.GlyphStatus.Reason

@get:StringRes
internal val GlyphStatus.label: Int
    get() = when (this) {
        GlyphStatus.Connecting -> R.string.status_connecting
        GlyphStatus.Ready -> R.string.status_ready
        is GlyphStatus.Unavailable -> when (reason) {
            Reason.WrongDevice -> R.string.status_wrong_device
            Reason.TimedOut -> R.string.status_timed_out
            Reason.Rejected -> R.string.status_rejected
            Reason.Failed -> R.string.status_failed
        }
    }
