package com.glyphmetronome

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher.Companion.keyIsDefined
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import kotlin.test.BeforeTest
import kotlin.test.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Runs the whole app with its real settings, but without a phone the lights never connect. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = MetronomeApplication::class)
class MainActivityTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    /** The saved settings are read on another thread, and the screen is empty until then. */
    @BeforeTest
    fun waitForSettings() = compose.waitUntilExactlyOneExists(hasContentDescription("Tempo"), timeoutMillis = 10_000)

    @Test
    fun `the slider and the step buttons change the tempo on the panel`() {
        compose.onNodeWithContentDescription("Tempo")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(150f) }
        compose.onNodeWithContentDescription("150 BPM").assertIsDisplayed()

        compose.onNodeWithContentDescription("One BPM faster").performClick()
        compose.onNodeWithContentDescription("151 BPM").assertIsDisplayed()
    }

    @Test
    fun `dismissing the settings returns to the metronome`() {
        openSettings()

        compose.onNode(keyIsDefined(SemanticsActions.Dismiss)).performSemanticsAction(SemanticsActions.Dismiss)

        compose.onNodeWithText("Light test").assertDoesNotExist()
        compose.onNodeWithText("Start").assertIsDisplayed()
    }

    @Test
    fun `the settings stay open when the activity is recreated`() {
        openSettings()

        compose.activityRule.scenario.recreate()

        compose.onNodeWithText("Light test").assertIsDisplayed()
    }

    @Test
    fun `going back from the light test shows the settings again`() {
        openSettings()

        compose.onNodeWithText("Light test").performClick()
        compose.onNodeWithText("Start light test").assertIsDisplayed()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

        compose.onNodeWithText("Start light test").assertDoesNotExist()
        compose.onNodeWithText("Light test").assertIsDisplayed()
    }

    private fun openSettings() {
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Light test").assertIsDisplayed()
    }
}
