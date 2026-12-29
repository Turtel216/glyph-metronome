package com.glyphmetronome.audio

import com.glyphmetronome.core.Tempo
import kotlin.time.Duration
import kotlinx.coroutines.flow.StateFlow

/** The settings that may change during playback. */
class PlaybackSettings(
    val tempo: StateFlow<Tempo>,
    val hasAccent: StateFlow<Boolean>,
    /** How long the lights wait after each click. */
    val lightOffset: StateFlow<Duration>,
)
