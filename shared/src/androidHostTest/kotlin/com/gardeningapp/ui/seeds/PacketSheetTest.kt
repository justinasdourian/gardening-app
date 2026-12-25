package com.gardeningapp.ui.seeds

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.gardeningapp.data.DayRange
import com.gardeningapp.data.GrowingInfo
import com.gardeningapp.data.PacketDetails
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PacketSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var openedPlanting: Long? = null
    private var isEditOpened = false

    private fun show(
        details: PacketDetails = SeedsPreviewData.details,
        canDelete: Boolean = false,
        isReadOnly: Boolean = false,
    ) {
        openedPlanting = null
        isEditOpened = false
        composeRule.setContent {
            GardenTheme {
                PacketSheet(
                    details = details,
                    canDelete = canDelete,
                    onOpenPlanting = { openedPlanting = it },
                    onEdit = { isEditOpened = true },
                    onDelete = {},
                    onDismiss = {},
                    isReadOnly = isReadOnly,
                )
            }
        }
    }

    @Test
    fun `the amount left is a read-only pill, with no picker`() {
        show()

        composeRule.onNodeWithContentDescription("Some left").assertIsDisplayed()
        composeRule.onNodeWithText("Full").assertDoesNotExist()
    }

    @Test
    fun `a packet shows its year, count and source`() {
        show()

        composeRule.onNodeWithText("2025").assertIsDisplayed()
        composeRule.onNodeWithText("30 seeds").assertIsDisplayed()
        composeRule.onNodeWithText("Baker Creek").assertIsDisplayed()
    }

    @Test
    fun `growing info is listed when the packet has it`() {
        val growing = GrowingInfo(daysToMaturity = DayRange(60, 75), spacing = "24 in")
        show(SeedsPreviewData.details.copy(packet = SeedsPreviewData.details.packet.copy(growing = growing)))

        composeRule.onNodeWithText("60–75").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("24 in").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Planting depth").assertDoesNotExist()
    }

    @Test
    fun `the read-only sheet never tells the gardener to edit`() {
        val packet = SeedsPreviewData.details.packet.copy(seedCount = null)
        show(SeedsPreviewData.details.copy(packet = packet), isReadOnly = true)

        composeRule.onNodeWithText("No growing info yet.").assertExists()
        composeRule.onNodeWithText("No seed count, so no estimate of what’s left.").assertExists()
        composeRule.onNodeWithText("Edit", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a packet without growing info says how to add it`() {
        show()

        composeRule.onNodeWithText("No growing info yet. Edit the packet to scan it in or type it.")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a planting that was planted from the packet opens its details`() {
        show()

        composeRule.onNodeWithText("Bed A").performScrollTo().performClick()

        assertEquals(2L, openedPlanting)
    }

    @Test
    fun `only the planting still in the ground is tagged Growing`() {
        show()

        composeRule.onAllNodesWithText("Growing").assertCountEquals(1)
        composeRule.onNodeWithText("Bed C").assertIsDisplayed()
        composeRule.onAllNodesWithText("Cleared", substring = true).assertCountEquals(0)
    }

    @Test
    fun `a sown planting says it was sown, not planted`() {
        val sown = SeedsPreviewData.details.plantedFrom.map {
            it.copy(planting = it.planting.copy(sowing = Sowing.Sown, plantCount = null))
        }

        show(SeedsPreviewData.details.copy(plantedFrom = sown))

        composeRule.onAllNodesWithText("Sown", substring = true).assertCountEquals(2)
        composeRule.onAllNodesWithText("Planted Oct", substring = true).assertCountEquals(0)
    }

    @Test
    fun `a packet nothing was planted from offers delete and has no planted list`() {
        show(SeedsPreviewData.details.copy(plantedFrom = emptyList()), canDelete = true)

        composeRule.onNodeWithText("Delete packet").assertIsDisplayed()
        composeRule.onAllNodesWithText("Planted from this packet").assertCountEquals(0)
    }

    @Test
    fun `a packet that was planted from can't be deleted and says why`() {
        show(canDelete = false)

        composeRule.onAllNodesWithText("Delete packet").assertCountEquals(0)
        composeRule.onNodeWithText("so it can’t be deleted", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `Edit packet is offered whether or not the packet can be deleted`() {
        show(canDelete = false)

        composeRule.onNodeWithText("Edit packet").performScrollTo().performClick()

        assertTrue(isEditOpened)
        composeRule.onAllNodesWithText("Delete packet").assertCountEquals(0)
    }
}
