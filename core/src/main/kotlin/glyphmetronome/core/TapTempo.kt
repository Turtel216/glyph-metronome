package com.glyphmetronome.core

import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

private val LONGEST_GAP = 2500.milliseconds

private const val MAX_TAPS = 5

/** Measures a tempo from taps. Each tap returns a new measurement and leaves this one unchanged. */
class TapTempo private constructor(
    private val taps: List<Duration>,
) {
    constructor() : this(emptyList())

    /** The average of the latest taps, or null when there are fewer than two. */
    val tempo: Tempo?
        get() =
            taps.takeIf { it.size >= 2 }?.let {
                val averageGap = (it.last() - it.first()) / (it.size - 1)
                Tempo.closestTo((1.minutes / averageGap).roundToInt())
            }

    /** [at] is the time of the tap on any clock that only moves forward. */
    fun tap(at: Duration): TapTempo {
        val continues = taps.lastOrNull()?.let { at - it in Duration.ZERO..LONGEST_GAP } ?: false
        return TapTempo(if (continues) (taps + at).takeLast(MAX_TAPS) else listOf(at))
    }
}
