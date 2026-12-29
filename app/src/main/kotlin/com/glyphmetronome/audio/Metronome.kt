package com.glyphmetronome.audio

import kotlinx.coroutines.flow.StateFlow

interface Metronome {
    val isPlaying: StateFlow<Boolean>

    /** The beat that is heard now, from 0 to 3, or null when nothing is playing. */
    val currentBeat: StateFlow<Int?>

    fun start()

    fun stop()
}
