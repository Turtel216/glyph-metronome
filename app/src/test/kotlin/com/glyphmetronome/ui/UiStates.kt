package com.glyphmetronome.ui

import com.glyphmetronome.glyph.GlyphStatus

/** A stopped metronome that every screen test can start from. */
internal val stoppedState = MetronomeUiState(
    bpm = 97,
    isPlaying = false,
    lightsEnabled = true,
    accentEnabled = false,
    lightOffsetMs = 35,
    glyphStatus = GlyphStatus.Ready,
)
