package com.gardeningapp.ui.notes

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
class NotesEditorScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var saves = 0
    private var closes = 0
    private var discards = 0

    private val state = NotesEditorUiState(
        isLoaded = true,
        cropName = "Tomato",
        variety = "Sungold",
        bedName = "Back fence",
        savedNotes = "Sweet",
        draft = "Sweet",
    )

    private fun show(state: NotesEditorUiState) {
        composeRule.setContent {
            GardenTheme {
                NotesEditorScreen(
                    state = state,
                    onDraftChange = {},
                    onSave = { saves++ },
                    onClose = { closes++ },
                    onKeepEditing = {},
                    onDiscard = { discards++ },
                )
            }
        }
    }

    @Test
    fun `the editor names the planting and offers Save and close`() {
        show(state)

        composeRule.onNodeWithText("Tomato · Sungold · Back fence").assertIsDisplayed()
        composeRule.onNodeWithText("Save").performClick()
        composeRule.onNodeWithContentDescription("Close without saving").performClick()

        assertEquals(1, saves)
        assertEquals(1, closes)
    }

    @Test
    fun `a planting without a variety leaves it out of the subtitle`() {
        show(state.copy(variety = null))

        composeRule.onNodeWithText("Tomato · Back fence").assertIsDisplayed()
    }

    @Test
    fun `the counter appears near the limit`() {
        show(state.copy(draft = "a".repeat(4_612)))

        composeRule.onNodeWithText("4,612 / 5,000").assertIsDisplayed()
    }

    @Test
    fun `the discard question offers to keep editing or discard`() {
        show(state.copy(draft = "Sweet and early", isDiscardAsked = true))

        composeRule.onNodeWithText("Discard your changes?").assertIsDisplayed()
        composeRule.onNodeWithText("Your new notes for this tomato won't be saved.").assertIsDisplayed()
        composeRule.onNodeWithText("Discard").performClick()

        assertEquals(1, discards)
    }
}
