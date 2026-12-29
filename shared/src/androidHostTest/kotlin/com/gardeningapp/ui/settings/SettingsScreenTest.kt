package com.gardeningapp.ui.settings

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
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
import kotlin.test.assertEquals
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
    fun `timing suggestions and animations are rows that say whether they are on`() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            GardenTheme {
                SettingsScreen(
                    state = state.copy(page = SettingsPage.Main, isHarvestBasketOn = false),
                    callbacks = SettingsCallbacks.None.copy(
                        onOpenTiming = { opened += "timing" },
                        onOpenAnimations = { opened += "animations" },
                    ),
                )
            }
        }

        composeRule.onNodeWithText("On").assertIsDisplayed()
        composeRule.onNodeWithText("Off").assertIsDisplayed()
        composeRule.onNodeWithText("Timing suggestions").performClick()
        composeRule.onNodeWithText("Animations").performClick()

        assertEquals(listOf("timing", "animations"), opened)
    }

    @Test
    fun `the timing page says her zone, and hides it while suggestions are off`() {
        val page = state.copy(page = SettingsPage.Timing, zipCode = "37206", zone = "7b")
        var shown by mutableStateOf(page)
        composeRule.setContent {
            GardenTheme { SettingsScreen(state = shown, callbacks = SettingsCallbacks.None) }
        }

        composeRule.onNodeWithText("Zone 7b · ZIP code 37206").assertIsDisplayed()

        shown = page.copy(zipCode = null)
        composeRule.onNodeWithText("Zone 7b").assertIsDisplayed()

        shown = page.copy(zipCode = null, zone = null)
        composeRule.onNodeWithText("Not set").assertIsDisplayed()

        shown = page.copy(isSuggestionsOn = false)
        composeRule.onNodeWithText("Your zone").assertDoesNotExist()
    }

    @Test
    fun `resetting says in bold that it can't be undone`() {
        show(state.copy(dialog = SettingsDialog.Reset))

        composeRule.onNodeWithText("You can’t undo this.", substring = true).assertIsDisplayed()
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
                    state = state.copy(page = SettingsPage.Animations),
                    callbacks = SettingsCallbacks.None.copy(onToggleHarvestBasket = { flipped += it }),
                )
            }
        }

        composeRule.onNodeWithText("Plays after you log a harvest.").performClick()

        assertEquals(listOf(false), flipped)
    }

    /** A shared test's package has no version until it is given one. */
    private fun installAsVersion(version: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        shadowOf(context.packageManager).getInternalMutablePackageInfo(context.packageName).versionName = version
    }
}
