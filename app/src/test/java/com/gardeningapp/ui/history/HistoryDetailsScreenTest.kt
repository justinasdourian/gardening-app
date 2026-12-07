package com.gardeningapp.ui.history

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.ui.theme.GardenTheme
import java.time.LocalDate
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HistoryDetailsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var backs = 0
    private var notesClicks = 0

    private fun show(entry: HistoryEntry) {
        composeRule.setContent {
            GardenTheme {
                HistoryDetailsScreen(
                    entry = entry,
                    today = LocalDate.of(2027, 10, 4),
                    onBack = { backs++ },
                    onNotesClick = { notesClicks++ },
                )
            }
        }
    }

    @Test
    fun `a cleared planting shows when it came out and how long it grew`() {
        show(HistoryPreviewData.entry)

        composeRule.onNodeWithText("Back fence").assertIsDisplayed()
        composeRule.onNodeWithText("Sep 18, 2027").assertIsDisplayed()
        composeRule.onNodeWithText("Grew for").assertIsDisplayed()
        composeRule.onNodeWithText("138 days").assertIsDisplayed()
    }

    @Test
    fun `back and the notes button report their presses`() {
        show(HistoryPreviewData.entry)

        composeRule.onNodeWithText("Edit notes").performClick()
        composeRule.onNodeWithContentDescription("Back to History").performClick()

        assertEquals(1, notesClicks)
        assertEquals(1, backs)
    }

    @Test
    fun `a growing planting without notes invites them`() {
        val entry = HistoryPreviewData.entry
        show(entry.copy(planting = entry.planting.copy(removedDate = null, notes = null)))

        composeRule.onNodeWithText("Still growing").assertIsDisplayed()
        composeRule.onNodeWithText("Growing for").assertIsDisplayed()
        composeRule.onNodeWithText("154 days").assertIsDisplayed()
        composeRule.onNodeWithText("Add notes").assertExists()
        composeRule.onNodeWithText("Write how much it produced", substring = true).assertExists()
    }
}
