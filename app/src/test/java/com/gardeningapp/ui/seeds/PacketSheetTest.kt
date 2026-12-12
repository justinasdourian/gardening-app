package com.gardeningapp.ui.seeds

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.gardeningapp.data.PacketDetails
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

    private fun show(details: PacketDetails = SeedsPreviewData.details, canDelete: Boolean = false) {
        openedPlanting = null
        isEditOpened = false
        composeRule.setContent {
            GardenTheme {
                PacketSheet(
                    details = details,
                    currentYear = SeedsPreviewData.YEAR,
                    canDelete = canDelete,
                    onAmountChange = {},
                    onOpenPlanting = { openedPlanting = it },
                    onEdit = { isEditOpened = true },
                    onDelete = {},
                    onDismiss = {},
                )
            }
        }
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
    fun `a packet nothing was planted from offers delete and has no planted list`() {
        show(SeedsPreviewData.details.copy(plantedFrom = emptyList()), canDelete = true)

        composeRule.onNodeWithText("Delete packet").assertIsDisplayed()
        composeRule.onAllNodesWithText("Planted from this packet").assertCountEquals(0)
    }

    @Test
    fun `a packet that was planted from can't be deleted and says why`() {
        show(canDelete = false)

        composeRule.onAllNodesWithText("Delete packet").assertCountEquals(0)
        composeRule.onNodeWithText("stays with your history", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `Edit packet is offered whether or not the packet can be deleted`() {
        show(canDelete = false)

        composeRule.onNodeWithText("Edit packet").performScrollTo().performClick()

        assertTrue(isEditOpened)
        composeRule.onAllNodesWithText("Delete packet").assertCountEquals(0)
    }
}
