package com.gardeningapp.ui.timing

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderSource
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.timing.SuggestionError
import com.gardeningapp.data.timing.SuggestionRequest
import com.gardeningapp.ui.planting.PlantingPreviewData
import com.gardeningapp.ui.reminders.ReminderRow
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
class TimingSectionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val planting = PlantingPreviewData.garlic
    private val asked = mutableListOf<Long>()
    private val added = mutableListOf<Long>()
    private var timing by mutableStateOf(TimingState(isOn = true))
    private var offer by mutableStateOf<ReminderRow?>(null)

    private fun show() {
        composeRule.setContent {
            GardenTheme {
                TimingSection(
                    planting = planting,
                    offer = offer,
                    timing = timing,
                    today = PlantingPreviewData.today,
                    callbacks = TimingCallbacks.None.copy(onAsk = { asked += it }, onAddFertilize = { added += it }),
                    modifier = Modifier.width(320.dp),
                )
            }
        }
    }

    private fun failed(error: SuggestionError) = timing.copy(
        requests = mapOf(
            planting.id to
                SuggestionRequest.Failed(error, planting.cropName, planting.variety, planting.sowing),
        ),
    )

    @Test
    fun `it asks on a tap, and says while it waits`() {
        show()

        composeRule.onNodeWithText("Suggest timing").performClick()
        timing = timing.copy(requests = mapOf(planting.id to SuggestionRequest.Loading))

        composeRule.onNodeWithText("Getting timing…").assertIsDisplayed()
        composeRule.onNodeWithText("Suggest timing").assertDoesNotExist()
        assertEquals(listOf(planting.id), asked)
    }

    @Test
    fun `a failure says why, and only a passing one can be tried again`() {
        timing = failed(SuggestionError.Offline)
        show()

        composeRule.onNodeWithText("You’re offline. Connect to get suggestions.").assertIsDisplayed()
        composeRule.onNodeWithText("Suggest timing").assertIsDisplayed()

        timing = failed(SuggestionError.Unavailable)
        composeRule.onNodeWithText("Couldn’t get suggestions. Try again later.").assertIsDisplayed()

        timing = failed(SuggestionError.DailyLimit)
        composeRule.onNodeWithText("You’ve reached today’s limit", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Suggest timing").assertDoesNotExist()

        timing = failed(SuggestionError.NotACrop)
        composeRule.onNodeWithText("Couldn’t find timing for “${planting.cropName}”", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Suggest timing").assertDoesNotExist()
    }

    @Test
    fun `switched off, there is no button`() {
        timing = TimingState(isOn = false)
        show()

        composeRule.onNodeWithText("Suggest timing").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w375dp-h667dp", fontScale = 2f)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `the Fertilize offer keeps its button whole at large text`() {
        offer = ReminderRow(
            Reminder(
                id = 3,
                plantingId = planting.id,
                type = ReminderType.Fertilize,
                dueDate = PlantingPreviewData.today,
                everyDays = 21,
                source = ReminderSource.Suggested,
            ),
            PlantingPreviewData.today,
        )
        show()

        composeRule.onNodeWithContentDescription("Add a Fertilize reminder").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Add", useUnmergedTree = true).assertIsDisplayed()

        assertEquals(listOf(planting.id), added)
    }
}
