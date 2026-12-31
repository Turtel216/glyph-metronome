package com.glyphmetronome.audio

import com.glyphmetronome.core.BeatClock
import com.glyphmetronome.core.BeatOutput
import com.glyphmetronome.core.BeatQueue
import com.glyphmetronome.core.ScheduledBeat
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.nanoseconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

private val CHECK_INTERVAL = 5.milliseconds

// A later flash would look out of step with the sound.
private val MAX_LATENESS = 30.milliseconds

/** Tells the output about each beat at the moment it is heard. */
class BeatDispatcher(
    private val output: BeatOutput,
    private val thread: CoroutineDispatcher,
    private val nanoTime: () -> Long = System::nanoTime,
    private val log: (String) -> Unit,
) {
    private val _currentBeat = MutableStateFlow<Int?>(null)

    /** The beat that was shown last, or null when nothing is playing. */
    val currentBeat: StateFlow<Int?> = _currentBeat.asStateFlow()

    /**
     * Runs until cancelled and returns once the output has stopped.
     *
     * The [offset] moves every beat. A negative one shows beats before they are heard, this might me stupid but time will tell.
     */
    suspend fun dispatch(beats: BeatQueue, clock: BeatClock, offset: StateFlow<Duration>): Unit =
        withContext(thread) {
            try {
                output.onStart()
                beats.asFlow().collect { beat ->
                    val lateness = waitFor { clock.nanoTimeOf(beat.frame)?.let { it.nanoseconds + offset.value } }
                    if (lateness <= MAX_LATENESS) {
                        _currentBeat.value = beat.indexInBar
                        output.onBeat(beat.indexInBar)
                    } else {
                        log("Skipped beat ${beat.indexInBar + 1}, it was $lateness late")
                    }
                }
            } finally {
                _currentBeat.value = null
                output.onStop()
            }
        }

    /**
     * Returns how much later than [due] it is once that time has come.
     *
     * Asks for the time again after every short wait, because it can change or be unknown for a while.
     */
    private suspend fun waitFor(due: () -> Duration?): Duration {
        while (true) {
            val remaining = due()?.let { it - nanoTime().nanoseconds }
            if (remaining != null && remaining <= Duration.ZERO) return -remaining
            delay(remaining?.coerceAtMost(CHECK_INTERVAL) ?: CHECK_INTERVAL)
        }
    }
}

/** The audio thread must not wake other threads, so this looks for new beats instead. */
private fun BeatQueue.asFlow(): Flow<ScheduledBeat> = flow {
    while (true) {
        poll()?.let { emit(it) } ?: delay(CHECK_INTERVAL)
    }
}
