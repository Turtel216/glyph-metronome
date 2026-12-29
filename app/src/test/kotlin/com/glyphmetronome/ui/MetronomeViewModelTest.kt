package com.glyphmetronome.ui

import com.glyphmetronome.audio.Metronome
import com.glyphmetronome.core.Tempo
import com.glyphmetronome.data.Settings
import com.glyphmetronome.data.SettingsRepository
import com.glyphmetronome.glyph.GlyphStatus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class MetronomeViewModelTest {

    private val metronome = FakeMetronome()
    private val settings = FakeSettingsRepository()
    private val glyphStatus = MutableStateFlow<GlyphStatus>(GlyphStatus.Connecting)

    @BeforeTest
    fun useTestDispatcher() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun restoreDispatcher() = Dispatchers.resetMain()

    @Test
    fun `the state is unknown until the settings are read`() = runTest {
        settings.saved.value = null
        val viewModel = viewModel()
        assertNull(viewModel.uiState.value)

        settings.saved.value = Settings(Tempo(87), hasAccent = false, hasLights = false, 15.milliseconds)
        glyphStatus.value = GlyphStatus.Ready

        assertEquals(
            MetronomeUiState(
                bpm = 87,
                isPlaying = false,
                lightsEnabled = false,
                accentEnabled = false,
                lightOffsetMs = 15,
                glyphStatus = GlyphStatus.Ready,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `the same button starts and stops`() = runTest {
        val viewModel = viewModel()

        assertEquals(
            listOf(true, false, true),
            List(3) { viewModel.togglePlayback(); viewModel.uiState.value?.isPlaying },
        )
    }

    @Test
    fun `the tempo changes in steps and stays within its limits`() = runTest {
        val viewModel = viewModel()

        repeat(3) { viewModel.changeTempo(by = 1) }
        assertEquals(123, viewModel.uiState.value?.bpm)

        viewModel.setTempo(240)
        viewModel.changeTempo(by = 1)
        assertEquals(240, viewModel.uiState.value?.bpm)

        viewModel.setTempo(30)
        viewModel.changeTempo(by = -1)
        assertEquals(30, viewModel.uiState.value?.bpm)
    }

    @Test
    fun `the second tap sets the tempo`() = runTest {
        val viewModel = viewModel()

        viewModel.tap(at = 0.milliseconds)
        assertEquals(120, viewModel.uiState.value?.bpm)

        viewModel.tap(at = 1_000.milliseconds)
        assertEquals(60, viewModel.uiState.value?.bpm)
    }

    @Test
    fun `a new tempo does not touch playback`() = runTest {
        val viewModel = viewModel()
        viewModel.togglePlayback()

        viewModel.setTempo(200)
        viewModel.changeTempo(by = -1)
        listOf(0, 400).forEach { viewModel.tap(at = it.milliseconds) }

        assertEquals(true, viewModel.uiState.value?.isPlaying)
        assertEquals(1, metronome.starts)
    }

    @Test
    fun `the switches change their own setting`() = runTest {
        val viewModel = viewModel()

        viewModel.setAccent(false)
        assertEquals(Settings(hasAccent = false), settings.saved.value)

        viewModel.setLights(false)
        assertEquals(Settings(hasAccent = false, hasLights = false), settings.saved.value)
    }

    @Test
    fun `the light offset stays within its limits`() = runTest {
        val viewModel = viewModel()

        assertEquals(
            listOf(-50, -10, 200),
            listOf(-500, -10, 500).map { viewModel.setLightOffset(it); viewModel.uiState.value?.lightOffsetMs },
        )
    }

    /** A view model with a screen that watches it. */
    private fun TestScope.viewModel() =
        MetronomeViewModel(metronome, settings, glyphStatus).also { viewModel ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        }
}

private class FakeMetronome : Metronome {
    override val isPlaying = MutableStateFlow(false)
    override val currentBeat = MutableStateFlow<Int?>(null)
    var starts = 0

    override fun start() {
        starts++
        isPlaying.value = true
    }

    override fun stop() {
        isPlaying.value = false
    }
}

private class FakeSettingsRepository : SettingsRepository {
    val saved = MutableStateFlow<Settings?>(Settings())

    override val settings = saved.filterNotNull()

    override fun update(change: (Settings) -> Settings) = saved.update { it?.let(change) }
}
