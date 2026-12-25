package com.gardeningapp.ui.components

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.gardeningapp.data.CropSuggestion
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class CropDropdownFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val crops = List(20) { CropSuggestion("Crop ${it + 10}", 0) }
    private val picked = mutableListOf<String>()

    private fun showFocused() {
        composeRule.setContent {
            GardenTheme {
                CropDropdownField("", { picked += it }, label = "Crop", placeholder = "e.g. Tomato", crops)
            }
        }
        composeRule.onNodeWithText("Crop").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `every crop can be scrolled to and picked`() {
        showFocused()

        composeRule.onNodeWithText("Crop 29").performScrollTo().performClick()

        assertEquals(listOf("Crop 29"), picked)
    }

    @Test
    @Config(fontScale = 2f)
    fun `at the largest font the list still scrolls`() {
        showFocused()

        composeRule.onNodeWithTag(CROP_LIST_TAG).assertExists()
        composeRule.onNodeWithText("Crop 29").performScrollTo().performClick()

        assertEquals(listOf("Crop 29"), picked)
    }
}
