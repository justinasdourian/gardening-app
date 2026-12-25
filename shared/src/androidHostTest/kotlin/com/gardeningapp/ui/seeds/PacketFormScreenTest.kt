package com.gardeningapp.ui.seeds

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.gardeningapp.data.CropSuggestion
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
                    onGrowingChange = { _, _ -> },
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
        show(PacketFormUiState(cropName = "Tom", cropSuggestions = listOf(CropSuggestion("Tomato", 0))))

        composeRule.onNodeWithText("Tom").performClick()
        composeRule.onNodeWithText("Tomato").performClick()

        assertEquals(listOf("crop:Tomato"), calls)
    }

    @Test
    fun `editing a packet titles the form and offers only Save`() {
        show(PacketFormUiState(cropName = "Tomato", isEditing = true))

        composeRule.onNodeWithText("Edit packet").assertExists()
        composeRule.onNodeWithText("Save").assertIsEnabled()
        composeRule.onAllNodesWithText("Save and add another").assertCountEquals(0)
    }

    @Test
    fun `a locked crop is read only and says why`() {
        show(PacketFormUiState(cropName = "Tomato", isEditing = true, isCropLocked = true))

        composeRule.onNodeWithText("You’ve planted from this packet", substring = true).assertExists()
        composeRule.onNodeWithText("e.g. Tomato").assertDoesNotExist()
    }

    @Test
    fun `the variety question offers everywhere or just this packet`() {
        var answer = ""
        composeRule.setContent {
            GardenTheme {
                VarietyScopeDialog(
                    prompt = VarietyScopePrompt("Sungold", "Sun Gold", otherPackets = 2, plantings = 1),
                    onEverywhere = { answer = "everywhere" },
                    onJustThisPacket = { answer = "just this" },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNodeWithText("Rename Sungold everywhere?").assertExists()
        composeRule.onNodeWithText("Sungold is also on 2 other packets and 1 planting", substring = true).assertExists()
        composeRule.onNodeWithText("Just this packet").performClick()
        assertEquals("just this", answer)
        composeRule.onNodeWithText("Rename everywhere").performClick()
        assertEquals("everywhere", answer)
    }
}
