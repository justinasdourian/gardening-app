package com.gardeningapp.ui.reminders

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import com.gardeningapp.ui.planting.PlantingPreviewData
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Typing days into the edit sheet, one character at a time, for a crop planted 30 days ago with no harvest date. */
@RunWith(RobolectricTestRunner::class)
class EditReminderDaysTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = PlantingPreviewData.today
    private val planting = PlantingPreviewData.garlic.copy(plantedDate = today.minusDays(30))
    private val harvest = Reminder(id = 1, plantingId = planting.id, type = ReminderType.Harvest)
    private var due: LocalDate? = null
    private var saved = 0

    private fun show() {
        composeRule.setContent {
            var form by remember {
                mutableStateOf(EditReminderForm.editing(harvest, planting, today, lastTime = null))
            }
            due = form.due
            GardenTheme {
                EditReminderSheet(
                    form = form,
                    subtitle = "Garlic",
                    callbacks = ReminderCallbacks.None.copy(
                        onFormChange = { change -> form = change(form) },
                        onSave = { saved++ },
                    ),
                    message = {},
                )
            }
        }
    }

    private fun field() = composeRule.onNode(hasSetTextAction())

    private fun save() = composeRule.onNodeWithText("Save")

    private fun type(text: String) = text.forEach { field().performTextInput(it.toString()) }

    @Test
    fun `typing 75 digit by digit keeps 75`() {
        show()

        type("75")

        field().assertTextContains("75")
        assertEquals(planting.plantedDate.plusDays(75), due)
        save().assertIsEnabled()
    }

    @Test
    fun `a number below the earliest is left as typed and can't be saved`() {
        show()

        type("7")

        field().assertTextContains("7")
        assertEquals(null, due)
        save().assertIsNotEnabled()
    }

    @Test
    fun `done raises a low number to the earliest`() {
        show()

        type("7")
        field().performImeAction()

        field().assertTextContains("30")
        assertEquals(today, due)
        save().assertIsEnabled()
    }

    @Test
    fun `leaving an emptied field brings back the last good number`() {
        show()
        type("75")

        field().performTextClearance()
        save().assertIsNotEnabled()
        field().performImeAction()

        field().assertTextContains("75")
        save().assertIsEnabled()
    }

    @Test
    fun `an emptied field with no number yet stays empty`() {
        show()

        type("7")
        field().performTextClearance()
        field().performImeAction()

        assertEquals(null, due)
        save().assertIsNotEnabled()
    }

    @Test
    fun `the minus and plus buttons replace a half typed number`() {
        show()
        type("7")

        composeRule.onNodeWithContentDescription(
            "More days",
        ).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()

        assertEquals(planting.plantedDate.plusDays(60), due)
        field().assertTextContains("60")
        save().assertIsEnabled()
    }
}
