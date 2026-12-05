package com.gardeningapp.ui.bed

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BedScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val clicked = mutableListOf<Square>()

    private fun showBed(state: BedUiState = sampleState()) {
        composeRule.setContent {
            GardenTheme {
                BedScreen(state = state, onSquareClick = { clicked += it }, overlayCallbacks = BedOverlayCallbacks.None)
            }
        }
    }

    private fun sampleState() = BedUiState(
        bed = BedPreviewData.bed,
        plantings = BedPreviewData.plantings,
        today = BedPreviewData.today,
    )

    @Test
    fun `the summary counts planted and planned squares`() {
        showBed()

        composeRule.onNodeWithText("8 of 32 squares planted · 1 planned").assertIsDisplayed()
    }

    @Test
    fun `squares are labeled by crop and one-based position`() {
        showBed()

        composeRule.onNodeWithContentDescription("Garlic, row 1, column 1").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Peas, planned, row 8, column 1").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Empty square, row 6, column 4").assertIsDisplayed()
    }

    @Test
    fun `tapping a square reports which one`() {
        showBed()

        composeRule.onNodeWithContentDescription("Empty square, row 6, column 4").performClick()

        assertEquals(listOf(Square(5, 3)), clicked)
    }

    @Test
    fun `the clear dialog asks when the crop came out`() {
        val state = sampleState().copy(overlay = Overlay.Clear(Square(0, 0), BedPreviewData.today))

        showBed(state)

        composeRule.onNodeWithText("When did the garlic come out?", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Dec 5, 2026").assertIsDisplayed()
    }
}
