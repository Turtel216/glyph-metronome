package com.glyphmetronome.lighttest

import com.glyphmetronome.glyph.CallTimes
import com.glyphmetronome.glyph.GlyphDriver
import com.glyphmetronome.glyph.GlyphStatus
import com.glyphmetronome.glyph.LIGHT_COUNT
import com.glyphmetronome.glyph.toCallTimes
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.measureTime

/** The phase is null when the test is not running. */
data class LightTestState(
    val phase: LightPhase? = null,
    val levels: List<Int> = List(LIGHT_COUNT) { 0 },
    val callTimes: CallTimes? = null,
)

/** Plays every phase and measures each light call. The glyph dispatcher must use a single thread. */
class LightTest(
    private val driver: GlyphDriver,
    private val scope: CoroutineScope,
    private val glyphDispatcher: CoroutineDispatcher,
    private val log: (String) -> Unit,
) {
    private val _state = MutableStateFlow(LightTestState())
    private var job: Job? = null

    val state: StateFlow<LightTestState> = _state.asStateFlow()

    fun toggle() {
        if (job?.isActive == true) cancel() else start()
    }

    fun cancel() {
        job?.cancel()
    }

    /** Returns once the lights are off. */
    suspend fun stop() {
        job?.cancelAndJoin()
    }

    private fun start() {
        job = scope.launch(glyphDispatcher) { play() }
    }

    private suspend fun play() {
        val durations = mutableListOf<Duration>()
        _state.value = LightTestState(phase = LightPhase.entries.first())
        driver.openSession()
        try {
            LightPhase.entries
                .asSequence()
                .flatMap { phase -> phase.frames.asSequence().map { phase to it } }
                .takeWhile { driver.status.value == GlyphStatus.Ready }
                .forEach { (phase, frame) ->
                    _state.update { it.copy(phase = phase, levels = frame.levels) }
                    val elapsed = measureTime { driver.write(frame.levels.toIntArray()) }
                    durations += elapsed
                    log("${phase.name} ${frame.levels} took $elapsed")
                    delay(frame.duration - elapsed)
                }
        } finally {
            driver.write(IntArray(LIGHT_COUNT))
            driver.closeSession()
            val callTimes = durations.toCallTimes()
            log("Summary: $callTimes")
            _state.value = LightTestState(callTimes = callTimes)
        }
    }
}
