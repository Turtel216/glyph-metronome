package com.glyphmetronome.audio

import com.glyphmetronome.core.BeatClock
import com.glyphmetronome.core.BeatListener
import com.glyphmetronome.core.BeatOutput
import com.glyphmetronome.core.Tempo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class MetronomeControllerTest {

    private val player = FakeClickPlayer()
    private val output = FakeBeatOutput()
    private val access = FakeAudioAccess()
    private val tempo = MutableStateFlow(Tempo(120))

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
    fun `a failure stops playback and the next start works`() = runTest {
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

    @Test
    fun `beats reach the output until the stop`() = runTest {
        val controller = controller()

        controller.start()
        runCurrent()
        (0..3).forEach { player.render(it, frame = 100L * it) }
        advanceTimeBy(250.milliseconds)
        controller.stop()
        advanceTimeBy(1.seconds)

        assertEquals(listOf(0, 1, 2), output.beats)
        assertFalse(output.isRunning)
    }

    @Test
    fun `a failure also stops the output`() = runTest {
        val controller = controller()

        controller.start()
        runCurrent()
        assertTrue(output.isRunning)
        player.totals.close(IllegalStateException("No audio"))
        runCurrent()

        assertFalse(output.isRunning)
    }

    @Test
    fun `stop and wait returns after everything has ended`() = runTest {
        val controller = controller()
        controller.start()
        runCurrent()

        controller.stopAndWait()

        assertEquals(0, player.active)
        assertFalse(output.isRunning)
    }

    @Test
    fun `stop and wait returns when nothing is playing`() = runTest {
        controller().stopAndWait()

        assertEquals(0, player.started)
    }

    @Test
    fun `a new tempo keeps playing`() = runTest {
        val controller = controller()
        controller.start()
        runCurrent()

        tempo.value = Tempo(240)
        runCurrent()

        assertTrue(controller.isPlaying.value)
        assertEquals(1, player.started)
    }

    @Test
    fun `losing the sound stops playback for good`() = runTest {
        val controller = controller()
        controller.start()
        runCurrent()

        access.isAllowed.value = false
        runCurrent()
        assertFalse(controller.isPlaying.value)
        assertEquals(0, player.active)
        assertFalse(output.isRunning)

        access.isAllowed.value = true
        runCurrent()
        assertFalse(controller.isPlaying.value)
        assertEquals(1, player.started)
    }

    @Test
    fun `nothing plays when the sound is not available`() = runTest {
        access.isAllowed.value = false
        val controller = controller()

        controller.start()
        runCurrent()

        assertFalse(controller.isPlaying.value)
        assertEquals(0, player.started)
    }

    @Test
    fun `the sound is held only during playback`() = runTest {
        val controller = controller()
        runCurrent()
        assertEquals(0, access.holders)

        controller.start()
        runCurrent()
        assertEquals(1, access.holders)

        controller.stop()
        runCurrent()
        assertEquals(0, access.holders)
    }

    private fun TestScope.controller() = MetronomeController(
        player = player,
        dispatcher = BeatDispatcher(
            output = output,
            thread = StandardTestDispatcher(testScheduler),
            nanoTime = { currentTime * 1_000_000 },
            log = {},
        ),
        audioAccess = access,
        settings = PlaybackSettings(tempo, MutableStateFlow(true), MutableStateFlow(Duration.ZERO)),
        scope = backgroundScope,
        log = {},
    )
}

private class FakeClickPlayer : ClickPlayer {
    var totals = Channel<Int>(Channel.UNLIMITED)
    var started = 0
    var active = 0

    private var listener: BeatListener? = null

    // One frame per millisecond
    override val sampleRate = 1_000

    fun render(indexInBar: Int, frame: Long) = listener?.onBeatRendered(indexInBar, frame)

    override fun play(
        tempo: StateFlow<Tempo>,
        hasAccent: StateFlow<Boolean>,
        clock: BeatClock,
        listener: BeatListener,
    ): Flow<Int> = flow {
        clock.update(frame = 0, nanoTime = 0)
        this@FakeClickPlayer.listener = listener
        started++
        active++
        try {
            emitAll(totals.receiveAsFlow())
        } finally {
            active--
        }
    }
}

private class FakeAudioAccess : AudioAccess {
    val isAllowed = MutableStateFlow(true)
    var holders = 0

    override fun hold(): Flow<Boolean> = isAllowed.onStart { holders++ }.onCompletion { holders-- }
}

private class FakeBeatOutput : BeatOutput {
    val beats = mutableListOf<Int>()
    var isRunning = false

    override fun onStart() {
        isRunning = true
    }

    override fun onBeat(indexInBar: Int) {
        beats += indexInBar
    }

    override fun onStop() {
        isRunning = false
    }
}
