package com.glyphmetronome.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

private const val SAMPLE_RATE = 48_000
private const val ACCENT = 1f
private const val REGULAR = 0.5f

class ClickRendererTest {
    // Clicks of a single sample show exactly where each beat was written.
    private val singleSamples = ClickSounds(floatArrayOf(ACCENT), floatArrayOf(REGULAR))

    @Test
    fun `clicks do not drift in ten minutes`() =
        listOf(30, 97, 137, 240).map(::Tempo).forEach { tempo ->
            val recording = Recording(renderer()).play(10.minutes, tempo)

            assertEquals(10 * tempo.bpm, recording.samples.size)
            recording.samples.keys.forEachIndexed { beat, frame ->
                val ideal = beat * tempo.framesPerBeat(SAMPLE_RATE)
                assertTrue(abs(frame - ideal) <= 0.5, "Beat $beat at ${tempo.bpm} BPM is at $frame, not $ideal")
            }
        }

    @Test
    fun `every click is announced at its own frame`() {
        val recording = Recording(renderer()).play(1.minutes, Tempo(97))

        assertEquals(recording.samples.keys.toList(), recording.beats.map { it.frame })
    }

    @Test
    fun `only the first beat of each bar is accented`() {
        val recording = Recording(renderer()).play(6.seconds, Tempo(120))

        assertEquals(List(3) { listOf(0, 1, 2, 3) }.flatten(), recording.beats.map { it.indexInBar })
        assertEquals(
            List(3) { listOf(ACCENT, REGULAR, REGULAR, REGULAR) }.flatten(),
            recording.samples.values.toList(),
        )
    }

    @Test
    fun `the first beat waits for the lead in`() {
        val recording = Recording(renderer(leadIn = 200.milliseconds)).play(1.seconds, Tempo(60))

        assertEquals(listOf(ScheduledBeat(0, 9_600)), recording.beats)
        assertEquals(mapOf(9_600L to ACCENT), recording.samples)
    }

    @Test
    fun `a click longer than the buffer is written whole and followed by silence`() {
        val ramp = List(1_000) { (it + 1) / 1_000f }
        val sounds = ClickSounds(accent = ramp.toFloatArray(), regular = floatArrayOf())

        val recording = Recording(renderer(sounds), bufferSize = 64).play(1.seconds, Tempo(60))

        assertEquals(ramp.withIndex().associate { (frame, sample) -> frame.toLong() to sample }, recording.samples)
    }

    @Test
    fun `a tempo change keeps the beat order and moves only later beats`() {
        val recording =
            Recording(renderer())
                .play(1200.milliseconds, Tempo(120))
                .play(2500.milliseconds, Tempo(60))

        assertEquals(
            listOf(
                ScheduledBeat(0, 0),
                ScheduledBeat(1, 24_000),
                ScheduledBeat(2, 48_000),
                // Already on its way when the tempo changed
                ScheduledBeat(3, 72_000),
                ScheduledBeat(0, 120_000),
                ScheduledBeat(1, 168_000),
            ),
            recording.beats,
        )
    }

    @Test
    fun `sweeping through every tempo never skips or repeats a beat`() {
        val beats =
            Tempo.RANGE
                .map(::Tempo)
                .fold(Recording(renderer())) { recording, tempo -> recording.play(100.milliseconds, tempo) }
                .beats

        assertEquals(List(beats.size) { it % BEATS_PER_BAR }, beats.map { it.indexInBar })
        assertTrue(beats.zipWithNext { a, b -> b.frame - a.frame }.all { it in 12_000..96_000 })
    }

    @Test
    fun `the accent can be turned off and on while playing`() {
        val recording = Recording(renderer())
            .play(2.seconds, Tempo(120))
            .play(2.seconds, Tempo(120), hasAccent = false)
            .play(2.seconds, Tempo(120))

        assertEquals(listOf(ACCENT, REGULAR, ACCENT), recording.samples.values.chunked(BEATS_PER_BAR) { it.first() })
        assertEquals(List(3) { listOf(0, 1, 2, 3) }.flatten(), recording.beats.map { it.indexInBar })
    }


    private fun renderer(
        sounds: ClickSounds = singleSamples,
        leadIn: Duration = Duration.ZERO,
    ) = ClickRenderer(SAMPLE_RATE, sounds, leadIn)
}

/** Plays into one reused buffer, like the real player, and remembers what came out. */
private class Recording(
    private val renderer: ClickRenderer,
    bufferSize: Int = 480,
) {
    private val buffer = FloatArray(bufferSize)
    private var position = 0L

    val beats = mutableListOf<ScheduledBeat>()

    /** Every sample that is not silent, by its frame. */
    val samples = mutableMapOf<Long, Float>()

    fun play(duration: Duration, tempo: Tempo, hasAccent: Boolean = true) = apply {
        val end = position + (duration.toDouble(DurationUnit.SECONDS) * SAMPLE_RATE).toLong()
        while (position < end) {
            renderer.render(buffer, tempo, hasAccent) { indexInBar, frame ->
                beats += ScheduledBeat(indexInBar, frame)
            }
            buffer.forEachIndexed { index, sample -> if (sample != 0f) samples[position + index] = sample }
            position += buffer.size
        }
    }
}
