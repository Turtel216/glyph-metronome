package com.glyphmetronome.data

import com.glyphmetronome.core.Tempo
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** Everything the app remembers between two starts. */
data class Settings(
    val tempo: Tempo = Tempo(120),
    val hasAccent: Boolean = true,
    val hasLights: Boolean = true,
    /** How long the lights wait after each click. They come before the click when this is negative. */
    val lightOffset: Duration = Duration.ZERO,
) {
    init {
        require(lightOffset in LIGHT_OFFSETS) { "Light offset must be within $LIGHT_OFFSETS but was $lightOffset" }
    }

    companion object {
        // Beats are known only shortly before they are heard, so the lights cannot come much earlier.
        val LIGHT_OFFSETS = (-50).milliseconds..200.milliseconds
    }
}
