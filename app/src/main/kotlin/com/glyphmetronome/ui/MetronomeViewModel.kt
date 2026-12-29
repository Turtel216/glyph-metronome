package com.glyphmetronome.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.glyphmetronome.audio.Metronome
import com.glyphmetronome.core.TapTempo
import com.glyphmetronome.core.Tempo
import com.glyphmetronome.data.Settings
import com.glyphmetronome.data.SettingsRepository
import com.glyphmetronome.glyph.GlyphStatus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MetronomeViewModel(
    private val metronome: Metronome,
    private val settings: SettingsRepository,
    glyphStatus: StateFlow<GlyphStatus>,
) : ViewModel() {

    private var taps = TapTempo()

    /** Null until the saved settings are known. */
    val uiState: StateFlow<MetronomeUiState?> =
        combine(settings.settings, metronome.isPlaying, glyphStatus, ::MetronomeUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Kept apart from the other state, so a beat redraws only the dots. */
    val currentBeat: StateFlow<Int?> = metronome.currentBeat

    fun togglePlayback() = if (metronome.isPlaying.value) metronome.stop() else metronome.start()

    fun setTempo(bpm: Int) = settings.update { it.copy(tempo = Tempo.closestTo(bpm)) }

    /** Counts from the latest tempo, so quick presses never get lost. */
    fun changeTempo(by: Int) = settings.update { it.copy(tempo = Tempo.closestTo(it.tempo.bpm + by)) }

    /** [at] is the time of the tap on any clock. */
    fun tap(at: Duration) {
        taps = taps.tap(at)
        taps.tempo?.let { setTempo(it.bpm) }
    }

    fun setAccent(isEnabled: Boolean) = settings.update { it.copy(hasAccent = isEnabled) }

    fun setLights(isEnabled: Boolean) = settings.update { it.copy(hasLights = isEnabled) }

    /** Moves a value outside the allowed range to the nearest limit. */
    fun setLightOffset(milliseconds: Int) =
        settings.update { it.copy(lightOffset = milliseconds.milliseconds.coerceIn(Settings.LIGHT_OFFSETS)) }
}
