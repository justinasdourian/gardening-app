package com.gardeningapp.ui.planting

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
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
}
