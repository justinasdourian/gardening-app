package com.gardeningapp.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SearchFieldTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the keyboard's search key leaves the field, which puts the keyboard away`() {
        composeRule.setContent {
            GardenTheme { SearchField(query = "", onQueryChange = {}, placeholder = "Search") }
        }
        composeRule.onNodeWithText("Search").performClick().assertIsFocused()

        composeRule.onNodeWithText("Search").performImeAction()

        composeRule.onNodeWithText("Search").assertIsNotFocused()
    }

    @Test
    fun `the search pill is husk, so it shows on the white screen`() {
        var husk = Color.Unspecified
        composeRule.setContent {
            GardenTheme {
                husk = MaterialTheme.colorScheme.surfaceContainer
                SearchField(query = "", onQueryChange = {}, placeholder = "Search")
            }
        }

        val pixels = composeRule.onRoot().captureToImage().toPixelMap()

        // Right of the placeholder, inside the pill.
        assertEquals(husk.toArgb(), pixels[pixels.width * 9 / 10, pixels.height / 2].toArgb())
    }
}
