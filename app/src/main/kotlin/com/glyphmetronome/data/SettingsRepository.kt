package com.glyphmetronome.data

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    /** Starts with the saved settings once they have been read. Every change follows right away. */
    val settings: Flow<Settings>

    /** Does nothing before the saved settings are known, so defaults can never replace them. */
    fun update(change: (Settings) -> Settings)
}
