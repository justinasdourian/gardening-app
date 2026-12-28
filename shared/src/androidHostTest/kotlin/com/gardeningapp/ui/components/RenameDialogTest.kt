package com.gardeningapp.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.rename_crop_taken
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class RenameDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var renamedTo: String? = null

    private fun show() {
        composeRule.setContent {
            GardenTheme {
                RenameDialog(
                    title = "Rename Pepper",
                    packetCount = 2,
                    plantingCount = 0,
                    currentName = "Pepper",
                    takenNames = listOf("Tomato"),
                    takenErrorRes = Res.string.rename_crop_taken,
                    onRename = { renamedTo = it },
                    onDismiss = {},
                )
            }
        }
    }

    private fun typeName(name: String) {
        composeRule.onNodeWithText("Pepper").performTextClearance()
        composeRule.onNodeWithText("New name").performTextInput(name)
    }

    @Test
    fun `the dialog says what it changes and starts with Rename off`() {
        show()

        composeRule.onNodeWithText("This will change it on 2 packets, History included.").assertIsDisplayed()
        composeRule.onNodeWithText("Rename").assertIsNotEnabled()
    }

    @Test
    fun `a name another one has, in any case, is refused with its spelling`() {
        show()

        typeName("tomato")

        composeRule.onNodeWithText("You already have a crop called Tomato. Pick another name.").assertIsDisplayed()
        composeRule.onNodeWithText("Rename").assertIsNotEnabled()
    }

    @Test
    @Config(qualifiers = "w320dp-h240dp", fontScale = 2f)
    fun `the name can be reached where a keyboard leaves the dialog little room`() {
        show()

        composeRule.onNodeWithText("New name").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a case-only change is allowed and sends the cleaned name`() {
        show()

        typeName("  PEPPER ")
        composeRule.onNodeWithText("Rename").assertIsEnabled().performClick()

        assertEquals("PEPPER", renamedTo)
    }
}
