package com.glyphmetronome.ui

import com.glyphmetronome.data.Settings
import com.glyphmetronome.glyph.GlyphStatus

data class MetronomeUiState(
    val bpm: Int,
    val isPlaying: Boolean,
    val lightsEnabled: Boolean,
    val accentEnabled: Boolean,
    val lightOffsetMs: Int,
    val glyphStatus: GlyphStatus,
) {
    constructor(settings: Settings, isPlaying: Boolean, glyphStatus: GlyphStatus) : this(
        bpm = settings.tempo.bpm,
        isPlaying = isPlaying,
        lightsEnabled = settings.hasLights,
        accentEnabled = settings.hasAccent,
        lightOffsetMs = settings.lightOffset.inWholeMilliseconds.toInt(),
        glyphStatus = glyphStatus,
    )
}
