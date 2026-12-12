package com.gardeningapp.ui.seeds

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PacketFormScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    private fun show(state: PacketFormUiState) {
        calls.clear()
        composeRule.setContent {
            GardenTheme {
                PacketFormScreen(
                    state = state,
                    onCropChange = { calls += "crop:$it" },
                    onVarietyChange = {},
                    onYearChange = {},
                    onCountChange = {},
                    onAmountChange = { _: SeedAmount -> },
                    onSourceChange = {},
                    onNotesChange = {},
                    onSave = { calls += "save" },
                    onSaveAndAddAnother = { calls += "another" },
                    onClose = { calls += "close" },
                )
            }
        }
    }

    @Test
    fun `both save buttons wait for a crop`() {
        show(PacketFormUiState())

        composeRule.onNodeWithText("Save").assertIsNotEnabled()
        composeRule.onNodeWithText("Save and add another").assertIsNotEnabled()
    }

    @Test
    fun `save and add another is its own action`() {
        show(PacketFormUiState(cropName = "Tomato"))

        composeRule.onNodeWithText("Save and add another").assertIsEnabled().performClick()

        assertEquals(listOf("another"), calls)
    }

    @Test
    fun `a suggestion fills the crop`() {
        show(PacketFormUiState(cropName = "Tom", cropSuggestions = listOf("Tomato")))

        composeRule.onNodeWithText("Tomato").performClick()

        assertEquals(listOf("crop:Tomato"), calls)
    }
}
