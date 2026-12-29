package com.gardeningapp.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LabeledTextFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the field being typed in keeps its focus when the text size changes`() {
        var fontScale by mutableFloatStateOf(1f)
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                GardenTheme { LabeledTextField(value = "Le", onValueChange = {}, label = "Crop") }
            }
        }
        composeRule.onNodeWithText("Le").performClick()
        val typedIn = composeRule.onNodeWithText("Le").fetchSemanticsNode().id

        fontScale = 2f
        composeRule.waitForIdle()

        // A field built anew, which closes an iPhone's keyboard, is a new node.
        assertEquals(typedIn, composeRule.onNodeWithText("Le").fetchSemanticsNode().id)
        composeRule.onNodeWithText("Le").assertIsFocused()
    }
}
