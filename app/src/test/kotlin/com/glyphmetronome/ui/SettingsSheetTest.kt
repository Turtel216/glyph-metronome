package com.glyphmetronome.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher.Companion.keyIsDefined
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.glyphmetronome.glyph.GlyphStatus
import com.glyphmetronome.glyph.GlyphStatus.Reason
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsSheetTest {

    @get:Rule
    val compose = createComposeRule()

    private var state by mutableStateOf(stoppedState)

    private var lightTestsOpened = 0
    private var dismissals = 0
    private val lights = mutableListOf<Boolean>()
    private val accents = mutableListOf<Boolean>()
    private val offsets = mutableListOf<Int>()

    @Test
    fun `each switch shows and changes its own setting`() {
        showSheet()

        compose.onNodeWithText("Flash the lights").assertIsOn().performClick()
        assertEquals(listOf(false) to emptyList<Boolean>(), lights to accents)

        compose.onNodeWithText("Accent on beat 1").assertIsOff().performClick()
        assertEquals(listOf(false) to listOf(true), lights to accents)
    }

    @Test
    fun `the switches follow the settings`() {
        showSheet()

        state = stoppedState.copy(lightsEnabled = false, accentEnabled = true)

        compose.onNodeWithText("Flash the lights").assertIsOff()
        compose.onNodeWithText("Accent on beat 1").assertIsOn()
    }

    @Test
    fun `the state of the lights is explained in words`() {
        showSheet()

        mapOf(
            GlyphStatus.Connecting to "connecting",
            GlyphStatus.Ready to "ready",
            GlyphStatus.Unavailable(Reason.WrongDevice) to "this is not a Phone (4b)",
            GlyphStatus.Unavailable(Reason.TimedOut) to "the light service did not answer, reopen the app to retry",
            GlyphStatus.Unavailable(Reason.Rejected) to "the light service refused this app",
            GlyphStatus.Unavailable(Reason.Failed) to "the connection was lost, reopen the app to retry",
        ).forEach { (status, words) ->
            state = stoppedState.copy(glyphStatus = status)
            compose.onNodeWithText("Lights: $words").assertIsDisplayed()
        }
    }

    @Test
    fun `the light offset shows its value and limits`() {
        showSheet()

        compose.onNodeWithContentDescription("Light offset")
            .assert(hasStateDescription("35 ms"))
            .assertRangeInfoEquals(ProgressBarRangeInfo(current = 35f, range = -50f..200f))
    }

    @Test
    fun `the light offset moves in steps of 5 ms`() {
        showSheet()

        listOf(-50f, -12f, 33f, 200f).forEach { value ->
            compose.onNodeWithContentDescription("Light offset")
                .performSemanticsAction(SemanticsActions.SetProgress) { it(value) }
        }

        assertEquals(listOf(-50, -10, 35, 200), offsets)
    }

    @Test
    fun `the light test opens only while the metronome is stopped`() {
        showSheet()
        compose.onNodeWithText("Light test").assertIsEnabled().performClick()
        assertEquals(1, lightTestsOpened)

        state = stoppedState.copy(isPlaying = true)
        compose.onNodeWithText("Light test").assertIsNotEnabled()
    }

    @Test
    fun `the sheet can be dismised`() {
        showSheet()
        compose.onNodeWithText("Settings").assertIsDisplayed()

        compose.onNode(keyIsDefined(SemanticsActions.Dismiss)).performSemanticsAction(SemanticsActions.Dismiss)

        compose.runOnIdle { assertEquals(1, dismissals) }
    }

    private fun showSheet() = compose.setContent {
        MetronomeTheme {
            SettingsSheet(
                state = state,
                onLightsChange = lights::add,
                onAccentChange = accents::add,
                onLightOffsetChange = offsets::add,
                onOpenLightTest = { lightTestsOpened++ },
                onDismiss = { dismissals++ },
            )
        }
    }
}
