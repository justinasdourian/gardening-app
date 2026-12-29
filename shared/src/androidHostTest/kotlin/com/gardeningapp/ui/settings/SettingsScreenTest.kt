package com.gardeningapp.ui.settings

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.UsualReminder
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SettingsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val toggled = mutableListOf<Pair<ReminderType, Boolean>>()
    private val edited = mutableListOf<ReminderType>()

    private val state = SettingsUiState(
        today = LocalDate(2026, 7, 6),
        page = SettingsPage.Reminders,
        isLoaded = true,
        usual = ReminderType.entries
            .filter { it != ReminderType.Custom }
            .associateWith { UsualReminder.default(it) },
        keptCounts = mapOf(ReminderType.Fertilize to 2),
    )

    private fun show(state: SettingsUiState = this.state) {
        composeRule.setContent {
            GardenTheme {
                SettingsScreen(
                    state = state,
                    callbacks = SettingsCallbacks.None.copy(
                        onToggleType = { type, isOn -> toggled += type to isOn },
                        onEditType = { edited += it },
                    ),
                )
            }
        }
    }

    @Test
    fun `each usual reminder says its timing and has its own switch`() {
        show()

        composeRule.onNodeWithText("On the planned day").assertIsDisplayed()
        composeRule.onNodeWithText("21 days after sowing").assertIsDisplayed()
        composeRule.onNodeWithText("On for 2 plantings").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Fertilize reminders").performScrollTo().assertIsOff().performClick()
        composeRule.onNodeWithText("21 days after sowing").performScrollTo().performClick()

        assertEquals(listOf(ReminderType.Fertilize to true), toggled)
        assertEquals(listOf(ReminderType.Thin), edited)
    }

    @Test
    fun `a blocked phone turns the switch off and says why`() {
        show(state.copy(isBlocked = true))

        composeRule.onNodeWithContentDescription("Notifications").assertIsOff()
        composeRule.onNodeWithText("Off in your phone’s settings. Tap to turn them on.").assertIsDisplayed()
    }

    @Test
    fun `the first page shows the version`() {
        installAsVersion("0.1.0-dev")
        show(state.copy(page = SettingsPage.Main))

        composeRule.onNodeWithText("Notifications on").assertIsDisplayed()
        composeRule.onNodeWithText("About Heirloom").assertIsDisplayed()
        composeRule.onNodeWithText("Version 0.1.0-dev").assertIsDisplayed()
    }

    @Test
    fun `About stands apart from the Animations section`() {
        show(state.copy(page = SettingsPage.Main))

        val animations = composeRule.onNodeWithText("A short animation after you log a harvest.").getBoundsInRoot()
        val about = composeRule.onNodeWithText("About Heirloom").getBoundsInRoot()

        assertTrue(about.top - animations.bottom >= Spacing.ExtraLarge)
    }

    @Test
    fun `the timing sheet keeps Save in reach`() {
        show(state.copy(sheet = TimingForm.of(UsualReminder.default(ReminderType.Fertilize))))

        composeRule.onNodeWithText("New timing applies to new plantings.").assertIsDisplayed()
        composeRule.onAllNodesWithText("Repeat every").onFirst().assertIsDisplayed()
        composeRule.onNodeWithText("Save").assertIsDisplayed()
    }

    @Test
    fun `a tap anywhere on the harvest basket row flips it`() {
        val flipped = mutableListOf<Boolean>()
        composeRule.setContent {
            GardenTheme {
                SettingsScreen(
                    state = state.copy(page = SettingsPage.Main),
                    callbacks = SettingsCallbacks.None.copy(onToggleHarvestBasket = { flipped += it }),
                )
            }
        }

        composeRule.onNodeWithText("A short animation after you log a harvest.").performClick()

        assertEquals(listOf(false), flipped)
    }

    /** A shared test's package has no version until it is given one. */
    private fun installAsVersion(version: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context.packageManager).getInternalMutablePackageInfo(context.packageName).versionName = version
    }
}
