package com.gardeningapp.ui.history

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.plusDays
import com.gardeningapp.ui.seeds.SeedsPreviewData
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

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
                    today = LocalDate(2027, 10, 4),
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
    fun `Undo clear shows only when offered, and reports its press`() {
        var undone = 0
        composeRule.setContent {
            GardenTheme {
                HistoryDetailsScreen(
                    entry = HistoryPreviewData.entry,
                    today = LocalDate(2027, 10, 4),
                    onBack = {},
                    onNotesClick = {},
                    onUndoClear = { undone++ },
                )
            }
        }

        composeRule.onNodeWithText("Undo clear").performClick()

        assertEquals(1, undone)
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
        composeRule.onNodeWithText("Add details such as when it peaked", substring = true).assertExists()
    }

    @Test
    fun `a crop and variety that can be renamed show pencils that report their presses`() {
        var renamed = emptyList<String>()
        composeRule.setContent {
            GardenTheme {
                HistoryDetailsScreen(
                    entry = HistoryPreviewData.entry,
                    today = LocalDate(2027, 10, 4),
                    onBack = {},
                    onNotesClick = {},
                    onRenameCrop = { renamed = renamed + "crop" },
                    onRenameVariety = { renamed = renamed + "variety" },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Rename Tomato").performClick()
        composeRule.onNodeWithContentDescription("Rename Cherokee Purple").performClick()

        assertEquals(listOf("crop", "variety"), renamed)
    }

    @Test
    fun `without a rename there are no pencils`() {
        show(HistoryPreviewData.entry)

        composeRule.onNodeWithContentDescription("Rename Tomato").assertDoesNotExist()
    }

    @Test
    fun `the packet a planting came from shows as a Seeds row that opens it`() {
        var opened = 0
        composeRule.setContent {
            GardenTheme {
                HistoryDetailsScreen(
                    entry = HistoryPreviewData.entry,
                    today = LocalDate(2027, 10, 4),
                    onBack = {},
                    onNotesClick = {},
                    seedPacket = SeedsPreviewData.packets.first(),
                    onOpenPacket = { opened++ },
                )
            }
        }

        composeRule.onNodeWithText("Seeds").assertIsDisplayed()
        composeRule.onNodeWithText("Sungold · 2025").performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `a planting from no packet has no Seeds row`() {
        show(HistoryPreviewData.entry)

        composeRule.onNodeWithText("Seeds").assertDoesNotExist()
    }

    @Test
    fun `a sown planting's date is labeled Sown`() {
        val entry = HistoryPreviewData.entry
        show(entry.copy(planting = entry.planting.copy(sowing = Sowing.Sown, plantCount = null)))

        composeRule.onNodeWithText("Sown").assertIsDisplayed()
        composeRule.onNodeWithText("Planted").assertDoesNotExist()
    }

    @Test
    fun `a planting that came out before its Start harvest day shows only the day it came out`() {
        val entry = HistoryPreviewData.entry
        val removed = LocalDate(2027, 9, 18)
        show(entry.copy(planting = entry.planting.copy(harvestStartedDate = removed.plusDays(1))))

        composeRule.onNodeWithText("Harvested").assertExists()
        composeRule.onAllNodesWithText("Sep 18, 2027").assertCountEquals(2)
        composeRule.onNodeWithText("Sep 19", substring = true).assertDoesNotExist()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `Undo clear lines up with the text above it`() {
        composeRule.setContent {
            GardenTheme {
                HistoryDetailsScreen(
                    entry = HistoryPreviewData.entry,
                    today = LocalDate(2027, 10, 4),
                    onBack = {},
                    onNotesClick = {},
                    onUndoClear = {},
                )
            }
        }

        fun left(text: String) = composeRule.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot().left

        assertEquals(left("Came out"), left("Undo clear"))
    }
}
