package com.glyphmetronome.core

@JvmInline
value class Tempo(
    val bpm: Int,
) {
    init {
        require(bpm in RANGE) { "Tempo must be within $RANGE BPM but was $bpm" }
    }

    /** The exact distance between two beats. Round only when placing a beat, so errors do not add up. */
    fun framesPerBeat(sampleRate: Int): Double = 60.0 * sampleRate / bpm

    companion object {
        val RANGE = 30..240

        /** Moves a value outside the range to the nearest limit. */
        fun closestTo(bpm: Int): Tempo = Tempo(bpm.coerceIn(RANGE))
    }
}
