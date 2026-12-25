package com.gardeningapp.ui.planting

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.theme.GardenTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class PlantingDetailsSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(qualifiers = "w360dp-h480dp", fontScale = 2f)
    fun `the sheet's actions can be scrolled to when large text fills the screen`() {
        composeRule.setContent {
            GardenTheme {
                PlantingDetailsSheet(
                    planting = PlantingPreviewData.garlic,
                    bedName = "Bed 2",
                    reminders = emptyList(),
                    packet = PlantingPreviewData.garlicPacket,
                    today = PlantingPreviewData.today,
                    onEditClick = {},
                    onClearClick = {},
                    onNotesClick = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Edit").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a sown planting says sown and has no plant count`() {
        composeRule.setContent {
            GardenTheme {
                PlantingDetailsSheet(
                    planting = PlantingPreviewData.garlic.copy(sowing = Sowing.Sown, plantCount = null),
                    bedName = "Bed 2",
                    reminders = emptyList(),
                    packet = null,
                    today = PlantingPreviewData.today,
                    onEditClick = {},
                    onClearClick = {},
                    onNotesClick = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Sown").assertDoesNotExist()
        composeRule.onAllNodesWithText("Planted", substring = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("Sown ", substring = true).assertCountEquals(1)
        composeRule.onAllNodesWithText("plants", substring = true).assertCountEquals(0)
    }

    @Test
    fun `a planned sowing says when it is planned to be sown`() {
        composeRule.setContent {
            GardenTheme {
                PlantingDetailsSheet(
                    planting = PlantingPreviewData.peas.copy(sowing = Sowing.Sown, plantCount = null),
                    bedName = "Bed 2",
                    reminders = emptyList(),
                    packet = null,
                    today = PlantingPreviewData.today,
                    onEditClick = {},
                    onClearClick = {},
                    onNotesClick = {},
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Planned to sow Feb 15, 2027").assertIsDisplayed()
    }
}
