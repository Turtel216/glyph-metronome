package com.glyphmetronome.ui

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class MetronomeScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf<MetronomeUiState?>(stoppedState)
    private lateinit var view: View

    private var toggles = 0
    private var settingsOpened = 0
    private val tempos = mutableListOf<Int>()
    private val steps = mutableListOf<Int>()
    private val taps = mutableListOf<Duration>()

    @Test
    fun `nothing is shown until the settings are read`() {
        state = null
        showScreen()
        compose.onAllNodesWithText("Start").assertCountEquals(0)
        compose.onNodeWithContentDescription("97 BPM").assertDoesNotExist()

        state = stoppedState
        compose.onNodeWithText("Start").assertIsDisplayed()
        compose.onNodeWithContentDescription("97 BPM").assertIsDisplayed()
    }

    @Test
    fun `the main button says what it does next`() {
        showScreen()
        compose.onNodeWithText("Start").performClick()
        assertEquals(1, toggles)

        state = stoppedState.copy(isPlaying = true)
        compose.onNodeWithText("Start").assertDoesNotExist()
        compose.onNodeWithText("Stop").performClick()
        assertEquals(2, toggles)
    }

    @Test
    fun `the screen stays on only while playing`() {
        showScreen()

        assertEquals(
            listOf(false, true, false),
            listOf(false, true, false).map { isPlaying ->
                state = stoppedState.copy(isPlaying = isPlaying)
                compose.runOnIdle { view.keepScreenOn }
            },
        )
    }

    @Test
    fun `the step buttons ask for one BPM less or more`() {
        showScreen()

        listOf("One BPM slower", "One BPM faster", "One BPM faster")
            .forEach { compose.onNodeWithContentDescription(it).performClick() }

        assertEquals(listOf(-1, 1, 1), steps)
    }

    @Test
    fun `the slider shows the temp and its limits`() {
        showScreen()

        compose.onNodeWithContentDescription("Tempo")
            .assert(hasStateDescription("97 BPM"))
            .assertRangeInfoEquals(ProgressBarRangeInfo(current = 97f, range = 30f..240f))
    }

    @Test
    fun `dragging the slider follows the finger to both ends`() {
        showScreen()

        compose.onNodeWithContentDescription("Tempo").performTouchInput {
            down(center)
            moveTo(centerRight + Offset(width / 4f, 0f))
            moveTo(centerLeft - Offset(width / 4f, 0f))
            up()
        }

        assertTrue(240 in tempos, "No fastest tempo in $tempos")
        assertEquals(30, tempos.last())
    }

    @Test
    fun `screen readers can move the slider`() {
        showScreen()

        compose.onNodeWithContentDescription("Tempo")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(150f) }

        assertEquals(listOf(150), tempos)
    }

    @Test
    fun `a tap counts when the finger lands`() {
        showScreen()
        val button = compose.onNodeWithContentDescription("Tap tempo")

        button.performTouchInput { down(center) }
        assertEquals(1, taps.size)

        button.performTouchInput { advanceEventTime(300); up() }
        assertEquals(1, taps.size)
    }

    @Test
    fun `the time between taps does not depend on how long they last`() {
        showScreen()

        compose.onNodeWithContentDescription("Tap tempo").performTouchInput {
            listOf(50L, 200L, 100L).forEach { held ->
                down(center)
                advanceEventTime(held)
                up()
                advanceEventTime(500 - held)
            }
        }

        assertEquals(List(2) { 500.milliseconds }, taps.zipWithNext { first, second -> second - first })
    }

    @Test
    fun `screen readers can tap the tempo`() {
        showScreen()

        compose.onNodeWithContentDescription("Tap tempo").performSemanticsAction(SemanticsActions.OnClick)

        assertEquals(1, taps.size)
    }

    @Test
    fun `the settings button opens the settings`() {
        showScreen()

        compose.onNodeWithContentDescription("Settings").performClick()

        assertEquals(1, settingsOpened)
    }

    @Test
    fun `every button is large enough to hit`() {
        showScreen()
        val buttons = compose.onAllNodes(hasClickAction())

        buttons.assertCountEquals(5)
        repeat(5) { buttons[it].assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp) }
    }

    @Test
    fun `the controls sit below the panel in a tall window`() {
        showScreen()

        assertTrue(boundsOf("97 BPM").bottom <= boundsOf("Tempo").top)
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land")
    fun `the controls sit beside the panel in a wide window`() {
        showScreen()

        assertTrue(boundsOf("97 BPM").right <= boundsOf("Tempo").left)
        compose.onNodeWithText("Start").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w411dp-h420dp")
    fun `a short window scrolls to the main button`() {
        showScreen()

        compose.onNodeWithText("Start").assertIsNotDisplayed().performScrollTo().performClick()

        assertEquals(1, toggles)
    }

    private fun showScreen() = compose.setContent {
        view = LocalView.current
        MetronomeTheme {
            MetronomeScreen(
                state = state,
                currentBeat = { null },
                onTogglePlayback = { toggles++ },
                onTempoChange = tempos::add,
                onTempoStep = steps::add,
                onTap = taps::add,
                onOpenSettings = { settingsOpened++ },
            )
        }
    }

    private fun boundsOf(description: String) =
        compose.onNodeWithContentDescription(description).getBoundsInRoot()
}
