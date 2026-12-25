package com.gardeningapp.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import com.gardeningapp.ui.theme.GardenTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LabeledTextFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var value by mutableStateOf("")
    private val reported = mutableListOf<String>()

    private fun show() {
        composeRule.setContent {
            GardenTheme { LabeledTextField(value = value, onValueChange = { reported += it }, label = "Notes") }
        }
    }

    private fun type(text: String) = composeRule.onNodeWithText("Notes").performTextInput(text)

    @Test
    fun `typing that runs ahead of the hoisted value is kept`() {
        show()
        type("a")
        type("b")

        value = reported.first()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("ab").assertExists()
    }

    @Test
    fun `a change from outside replaces the text`() {
        show()
        type("tom")

        value = "Tomato"
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Tomato").assertExists()
    }
}
