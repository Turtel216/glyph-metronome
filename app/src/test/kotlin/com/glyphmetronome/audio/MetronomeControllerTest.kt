package com.glyphmetronome.audio

import com.glyphmetronome.core.BeatListener
import com.glyphmetronome.core.Tempo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class MetronomeControllerTest {

    private val player = FakeClickPlayer()

    @Test
    fun `nothing plays before the start`() = runTest {
        val controller = controller()
        runCurrent()

        assertFalse(controller.isPlaying.value)
        assertEquals(0, player.started)
    }

    @Test
    fun `start plays and stop ends it`() = runTest {
        val controller = controller()

        controller.start()
        runCurrent()
        assertTrue(controller.isPlaying.value)
        assertEquals(1, player.active)

        controller.stop()
        runCurrent()
        assertFalse(controller.isPlaying.value)
        assertEquals(0, player.active)
    }

    @Test
    fun `starting twice plays once`() = runTest {
        val controller = controller()

        repeat(2) {
            controller.start()
            runCurrent()
        }

        assertEquals(1, player.started)
    }

    @Test
    fun `the last result stays after a stop and clears on the next start`() = runTest {
        val controller = controller()

        controller.start()
        runCurrent()
        listOf(1, 3).forEach { player.totals.trySend(it) }
        runCurrent()
        controller.stop()
        runCurrent()
        assertEquals(Underruns(whileStarting = 1, afterwards = 2), controller.underruns.value)

        controller.start()
        runCurrent()
        assertNull(controller.underruns.value)
    }

    @Test
    fun `a failure stops playback and the nex t start works`() = runTest {
        val controller = controller()

        controller.start()
        runCurrent()
        player.totals.close(IllegalStateException("No audio"))
        runCurrent()
        assertFalse(controller.isPlaying.value)

        player.totals = Channel(Channel.UNLIMITED)
        controller.start()
        runCurrent()
        assertTrue(controller.isPlaying.value)
        assertEquals(1, player.active)
    }

    private fun TestScope.controller() = MetronomeController(player, backgroundScope, log = {})
}

private class FakeClickPlayer : ClickPlayer {
    var totals = Channel<Int>(Channel.UNLIMITED)
    var started = 0
    var active = 0

    override fun play(tempo: StateFlow<Tempo>, listener: BeatListener): Flow<Int> = flow {
        started++
        active++
        try {
            emitAll(totals.receiveAsFlow())
        } finally {
            active--
        }
    }
}
