package com.glyphmetronome.core

import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BeatQueueTest {

    private val queue = BeatQueue()

    @Test
    fun `an empty queue has no beat`() = assertNull(queue.poll())

    @Test
    fun `beats come out once and in order`() {
        val beats = beats(3)
        beats.forEach(queue::add)

        assertEquals(beats, queue.drain())
        assertNull(queue.poll())
    }

    @Test
    fun `the slots are used again after a beat is taken`() {
        val beats = beats(100)

        assertEquals(beats, beats.chunked(7).flatMap { chunk -> chunk.forEach(queue::add); queue.drain() })
    }

    @Test
    fun `a full queue keeps the oldest beats`() {
        val beats = beats(20)
        beats.forEach(queue::add)

        assertEquals(beats.take(16), queue.drain())
    }

    @Test
    fun `beats arrive whole and in order from another thread`() {
        val beats = beats(200_000)
        val producer = thread { beats.forEach(queue::add) }

        val received = buildList {
            while (producer.isAlive) addAll(queue.drain())
            addAll(queue.drain())
        }

        assertTrue(received.isNotEmpty())
        assertTrue(received.zipWithNext().all { (a, b) -> a.frame < b.frame })
        assertTrue(received.all { it == beats[it.frame.toInt()] })
    }

    private fun beats(count: Int) = List(count) { ScheduledBeat(it % BEATS_PER_BAR, it.toLong()) }
}

private fun BeatQueue.add(beat: ScheduledBeat) = onBeatRendered(beat.indexInBar, beat.frame)

private fun BeatQueue.drain(): List<ScheduledBeat> = generateSequence(::poll).toList()
