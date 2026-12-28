package com.glyphmetronome.audio

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.runningFold

/**
 * Tracks often the audio ran out of samples.
 *
 * A few are normal while the audio starts, so those are counted apart.
 */
data class Underruns(
    val whileStarting: Int,
    val afterwards: Int = 0,
)

/** Expects running totals. The first one marks the end of the start. */
fun Flow<Int>.toUnderruns(): Flow<Underruns> =
    runningFold(null as Underruns?) { previous, total ->
        previous?.copy(afterwards = total - previous.whileStarting) ?: Underruns(whileStarting = total)
    }.filterNotNull()
