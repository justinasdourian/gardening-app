package com.gardeningapp.ui.reminders

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.LastTime
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderSource
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.plusDays
import com.gardeningapp.ui.planting.PlantingDetailsSheet
import com.gardeningapp.ui.planting.PlantingPreviewData
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.yard.SelectedPlantingTray
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
class ReminderScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = PlantingPreviewData.today
    private val garlic = PlantingPreviewData.garlic
    private val thin = Reminder(
        id = 7,
        plantingId = garlic.id,
        type = ReminderType.Thin,
        dueDate = today.plusDays(1),
        startingDays = 21,
        source = ReminderSource.Usual,
    )

    @Test
    @Config(qualifiers = "w375dp-h667dp", fontScale = 2f)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `at large text Done stays whole under a card that scrolls`() {
        composeRule.setContent {
            GardenTheme {
                SelectedPlantingTray(
                    planting = garlic,
                    drawnArea = garlic.area,
                    today = today,
                    onDetailsClick = {},
                    onClearClick = {},
                    onCloseClick = {},
                    modifier = Modifier.height(330.dp),
                    reminder = TrayReminder.Next(ReminderRow(thin, thin.dueDate), canFinish = true),
                    isHarvestNear = true,
                )
            }
        }

        val done = composeRule.onNodeWithText("Done").assertIsDisplayed().getBoundsInRoot()
        assertTrue(done.bottom - done.top >= 40.dp, "Done shows ${done.bottom - done.top} of its height")
    }

    @Test
    fun `the planting lists its reminders and opens one`() {
        var opened = 0L
        composeRule.setContent {
            GardenTheme {
                PlantingDetailsSheet(
                    planting = garlic,
                    bedName = "Bed 2",
                    packet = null,
                    reminders = listOf(ReminderRow(thin, thin.dueDate)),
                    today = today,
                    onEditClick = {},
                    onClearClick = {},
                    onNotesClick = {},
                    onDismiss = {},
                    lastTimes = mapOf(ReminderType.Thin to LastTime(26)),
                    reminderCallbacks = ReminderCallbacks.None.copy(onOpen = { opened = it }),
                )
            }
        }

        composeRule.onNodeWithText("Last time, you thinned these after 26 days.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add a reminder").assertExists()
        composeRule.onNodeWithText("Notify me about this planting").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Thin").performScrollTo().performClick()

        assertEquals(7L, opened)
    }

    @Test
    fun `a done day before the planted date is left off until the date moves back`() {
        val doneOn = garlic.plantedDate.plusDays(10)
        val done = thin.copy(firstDoneDate = doneOn, lastDoneDate = doneOn, isFinished = true)
        var planted by mutableStateOf(doneOn.plusDays(1))
        composeRule.setContent {
            GardenTheme {
                ReminderList(
                    planting = garlic.copy(plantedDate = planted),
                    rows = listOf(ReminderRow(done, done.dueDate)),
                    lastTimes = emptyMap(),
                    today = today,
                    callbacks = ReminderCallbacks.None,
                )
            }
        }

        composeRule.onNodeWithText("Done").assertExists()

        planted = doneOn

        composeRule.onNodeWithText("Done Fri, Oct 30").assertExists()
    }

    @Test
    fun `deleting Harvest says the date stays on the planting`() {
        composeRule.setContent {
            GardenTheme {
                DeleteReminderDialog(
                    reminder = thin.copy(type = ReminderType.Harvest),
                    name = "Garlic",
                    bedName = "Bed 2",
                    onConfirm = {},
                    onKeep = {},
                )
            }
        }

        composeRule
            .onNodeWithText("You won’t be reminded to harvest Garlic. The harvest date stays on the planting.")
            .assertIsDisplayed()
    }

    @Test
    fun `the map tray finishes the next reminder`() {
        var finished = 0L
        composeRule.setContent {
            GardenTheme {
                SelectedPlantingTray(
                    planting = garlic,
                    drawnArea = garlic.area,
                    today = today,
                    onDetailsClick = {},
                    onClearClick = {},
                    onCloseClick = {},
                    reminder = TrayReminder.Next(ReminderRow(thin, thin.dueDate), canFinish = true),
                    reminderCallbacks = ReminderCallbacks.None.copy(onFinish = { finished = it }),
                )
            }
        }

        composeRule.onNodeWithText("Next: Thin, ", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Done").performClick()

        assertEquals(7L, finished)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp", fontScale = 2f)
    fun `Save stays on screen in the edit sheet at large text`() {
        val form = EditReminderForm.editing(thin, garlic, today, lastTime = LastTime(26)).withDue(today.plusDays(3))
        composeRule.setContent {
            GardenTheme { EditReminderSheet(form, "Garlic · Bed 2", ReminderCallbacks.None, message = {}) }
        }

        composeRule.onNodeWithText("Save").assertIsDisplayed().assertIsEnabled()
    }

    @Test
    fun `the tray keeps its buttons on screen where there is no room for all of it`() {
        composeRule.setContent {
            GardenTheme {
                SelectedPlantingTray(
                    planting = garlic,
                    drawnArea = garlic.area,
                    today = today,
                    onDetailsClick = {},
                    onClearClick = {},
                    onCloseClick = {},
                    modifier = Modifier.height(180.dp),
                    reminder = TrayReminder.Next(ReminderRow(thin, thin.dueDate), canFinish = true),
                    isHarvestNear = true,
                )
            }
        }

        listOf("Log harvest", "Details", "Clear", "Close").forEach {
            composeRule.onNodeWithText(it).assertIsDisplayed()
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `the tray's text buttons line up with the text above them`() {
        composeRule.setContent {
            GardenTheme {
                SelectedPlantingTray(
                    planting = PlantingPreviewData.garlic,
                    drawnArea = PlantingPreviewData.garlic.area,
                    today = PlantingPreviewData.today,
                    onDetailsClick = {},
                    onClearClick = {},
                    onCloseClick = {},
                )
            }
        }
        val name = with(PlantingPreviewData.garlic) { variety?.let { "$cropName · $it" } ?: cropName }

        fun left(text: String) = composeRule.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot().left

        assertEquals(left(name), left("Log harvest"))
    }

    @Test
    fun `a suggested date says which zone it was for, even a round later`() {
        val repeat = thin.copy(
            type = ReminderType.Fertilize,
            dueDate = today.plusDays(23),
            startingDays = 21,
            everyDays = 21,
            source = ReminderSource.Suggested,
        )
        val form = EditReminderForm.editing(repeat, garlic.copy(suggestedZone = "7b"), today, lastTime = null)

        assertEquals("7b", form.suggestedZone)
        val later = form.withDue(garlic.plantedDate.plusDays(42))
        assertTrue(later.isAt(21))
        assertFalse(later.withDue(garlic.plantedDate.plusDays(43)).isAt(21))
    }

    @Test
    @Config(qualifiers = "w375dp-h667dp", fontScale = 2f)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `at large text Suggest timing stays whole under a tray with no harvest date`() {
        composeRule.setContent {
            GardenTheme {
                SelectedPlantingTray(
                    planting = garlic,
                    drawnArea = garlic.area,
                    today = today,
                    onDetailsClick = {},
                    onClearClick = {},
                    onCloseClick = {},
                    modifier = Modifier.height(330.dp),
                    onSuggestClick = {},
                )
            }
        }

        val button = composeRule.onNodeWithText("Suggest timing").assertIsDisplayed().getBoundsInRoot()
        assertTrue(button.bottom - button.top >= 40.dp, "It shows ${button.bottom - button.top} of its height")
    }

    @Test
    @Config(qualifiers = "w375dp-h667dp", fontScale = 2f)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `at large text every action on a reminder can be reached`() {
        val repeat = thin.copy(type = ReminderType.Fertilize, everyDays = 21)
        composeRule.setContent {
            GardenTheme {
                EditReminderSheet(
                    form = EditReminderForm.editing(repeat, garlic, today, lastTime = null),
                    subtitle = "Garlic · Bed 2",
                    callbacks = ReminderCallbacks.None,
                    message = {},
                )
            }
        }

        for (action in listOf("Mark done", "Skip this one", "Delete")) {
            composeRule.onNodeWithText(action).performScrollTo().assertIsDisplayed()
        }
    }
}
