package com.gardeningapp.ui.yard

import android.provider.Settings
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WelcomeYardTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var addBedClicks = 0

    private fun showWelcome(start: WelcomeStart) {
        composeRule.setContent { GardenTheme { WelcomeYard(start, onAddBedClick = { addBedClicks++ }) } }
    }

    @Test
    fun `the mark and wordmark read as one Heirloom`() {
        showWelcome(WelcomeStart.ShowEnd)

        composeRule.onNodeWithContentDescription("Heirloom").assertIsDisplayed()
    }

    @Test
    fun `before the splash leaves, the invitation stays out of the accessibility tree`() {
        composeRule.mainClock.autoAdvance = false
        showWelcome(WelcomeStart.WaitForSplash)

        composeRule.onNodeWithText("Add your first bed").assertDoesNotExist()
    }

    @Test
    fun `a tap skips to the end and the button works at once`() {
        composeRule.mainClock.autoAdvance = false
        showWelcome(WelcomeStart.Play)
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithContentDescription("Heirloom").performTouchInput { click() }
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithText("Add your first bed").assertIsEnabled().performClick()
        assertEquals(1, addBedClicks)
    }

    @Test
    fun `after a recreation the welcome shows its end without replaying`() {
        showWelcome(WelcomeStart.ShowEnd)

        composeRule.onNodeWithText("Start your yard").assertIsDisplayed()
        composeRule.onNodeWithText("Add your first bed").assertIsEnabled()
    }

    @Test
    fun `with animations off the end shows at once`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        composeRule.mainClock.autoAdvance = false
        showWelcome(WelcomeStart.Play)
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithText("Add your first bed").assertIsEnabled()
    }
}
