package com.gardeningapp.ui.components

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.gardeningapp.data.GardenUndo
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_message_moved
import com.gardeningapp.ui.planting.PlantingDetailsSheet
import com.gardeningapp.ui.planting.PlantingPreviewData
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val MESSAGE = "Harvest moved to Sat, Apr 4."

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rUS-w411dp-h891dp")
class SheetMessageTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate(2026, 4, 1)
    private val message = Message(
        Res.string.reminder_message_moved,
        listOf("Harvest", LocalDate(2026, 4, 4)),
        undo = GardenUndo.NOTHING,
    )

    @Test
    fun `a message on a sheet with a footer stays above its button`() {
        composeRule.setContent {
            GardenTheme {
                ReminderSheetFrame(
                    title = "Log harvest",
                    subtitle = "Lettuce · Salad bed",
                    onDismiss = {},
                    message = { MessageHost(message, today, onDismiss = {}, onUndo = {}) },
                    footer = { Button(onClick = {}) { Text("Save") } },
                ) { Text("Harvest date") }
            }
        }

        assertMessageEndsAbove("Save")
        composeRule.onNodeWithText("Undo").assertExists()
    }

    @Test
    fun `a message on a sheet without a footer covers none of its content`() {
        composeRule.setContent {
            GardenTheme {
                ReminderSheetFrame(
                    title = "Add reminder",
                    subtitle = "Lettuce · Salad bed",
                    onDismiss = {},
                    message = { MessageHost(message, today, onDismiss = {}, onUndo = {}) },
                ) { Button(onClick = {}) { Text("New reminder") } }
            }
        }

        val button = composeRule.onNodeWithText("New reminder").getBoundsInRoot()
        val snackbar = composeRule.onNodeWithText(MESSAGE).getBoundsInRoot()

        assertTrue(button.bottom <= snackbar.top, "button ends at ${button.bottom}, message starts at ${snackbar.top}")
    }

    @Test
    fun `a message on the planting details stays under Edit`() {
        composeRule.setContent {
            GardenTheme {
                PlantingDetailsSheet(
                    planting = PlantingPreviewData.garlic,
                    bedName = "Bed 2",
                    reminders = emptyList(),
                    packet = null,
                    today = PlantingPreviewData.today,
                    onEditClick = {},
                    onClearClick = {},
                    onNotesClick = {},
                    onDismiss = {},
                    message = { MessageHost(message, today, onDismiss = {}, onUndo = {}) },
                )
            }
        }

        composeRule.onNodeWithText("Edit").performScrollTo()

        assertMessageEndsAbove("Edit", isMessageFirst = false)
    }

    /** The button and the message don't share any height: by default the message is the upper one. */
    private fun assertMessageEndsAbove(button: String, isMessageFirst: Boolean = true) {
        val buttonBounds = composeRule.onNodeWithText(button).getBoundsInRoot()
        val snackbar = composeRule.onNodeWithText(MESSAGE).getBoundsInRoot()
        val (upper, lower) = if (isMessageFirst) snackbar to buttonBounds else buttonBounds to snackbar

        assertTrue(upper.bottom <= lower.top, "$button is at $buttonBounds, the message at $snackbar")
    }
}
