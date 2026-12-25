package com.glyphmetronome.lighttest

import kotlin.math.ceil
import kotlin.time.Duration

/** How long the light calls took. */
data class CallTimes(
    val count: Int,
    val median: Duration,
    /** The slowest 5 percent of calls took at least this long. */
    val slowest5Percent: Duration,
    val max: Duration,
)

/** Returns null when there is nothing to summarise. */
fun List<Duration>.toCallTimes(): CallTimes? =
    sorted().takeIf { it.isNotEmpty() }?.let { sorted ->
        CallTimes(
            count = sorted.size,
            median = sorted.percentile(50),
            slowest5Percent = sorted.percentile(95),
            max = sorted.last(),
        )
    }

private fun List<Duration>.percentile(percent: Int): Duration = this[ceil(size * percent / 100.0).toInt() - 1]
