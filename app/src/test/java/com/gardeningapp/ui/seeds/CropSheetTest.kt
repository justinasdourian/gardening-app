package com.gardeningapp.ui.seeds

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.gardeningapp.data.CropDetails
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CropSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var openedPacket: Long? = null
    private var openedPlanting: Long? = null
    private var isRenameOpened = false

    private fun show(details: CropDetails = SeedsPreviewData.cropDetails) {
        composeRule.setContent {
            GardenTheme {
                CropSheet(
                    details = details,
                    onRename = { isRenameOpened = true },
                    onOpenPacket = { openedPacket = it },
                    onOpenPlanting = { openedPlanting = it },
                    onDismiss = {},
                )
            }
        }
    }

    @Test
    fun `the sheet names the crop and what uses it, and each variety too`() {
        show()

        composeRule.onNodeWithText("Tomato").assertIsDisplayed()
        composeRule.onNodeWithText("3 packets · 5 plantings").assertIsDisplayed()
        composeRule.onNodeWithText("1 packet · 2 plantings").assertIsDisplayed()
        composeRule.onNodeWithText("2 plantings").assertIsDisplayed()
    }

    @Test
    fun `the pencil starts a rename`() {
        show()

        composeRule.onNodeWithContentDescription("Rename Tomato").performClick()

        assertTrue(isRenameOpened)
    }

    @Test
    fun `a variety with a packet opens its newest packet`() {
        show()

        composeRule.onNodeWithText("Sungold").performScrollTo().performClick()

        assertEquals(1L, openedPacket)
    }

    @Test
    fun `a variety with only plantings opens its newest planting`() {
        show()

        composeRule.onNodeWithText("Roma").performScrollTo().performClick()

        assertEquals(5L, openedPlanting)
    }
}
