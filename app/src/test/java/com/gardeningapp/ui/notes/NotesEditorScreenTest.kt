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

    private var closes = 0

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
                    onClose = { closes++ },
                )
            }
        }
    }

    @Test
    fun `the editor names the planting, and Save and close both leave it`() {
        show(state)

        composeRule.onNodeWithText("Tomato · Sungold · Back fence").assertIsDisplayed()
        composeRule.onNodeWithText("Save").performClick()
        composeRule.onNodeWithContentDescription("Close").performClick()

        assertEquals(2, closes)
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
}
