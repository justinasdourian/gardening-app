package com.gardeningapp.ui.components

import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
// Real text widths; the default mode measures every character as one pixel.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FitRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(width: Dp, isStackReversed: Boolean = false) {
        composeRule.setContent {
            GardenTheme {
                FitRow(spacing = 8.dp, modifier = Modifier.requiredWidth(width), isStackReversed = isStackReversed) {
                    Button(onClick = {}) { Text("Edit") }
                    Button(onClick = {}) { Text("Save and scan another") }
                }
            }
        }
    }

    private fun bounds(text: String): DpRect = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    @Test
    fun `buttons that fit share the row equally`() {
        show(width = 500.dp)

        assertEquals(bounds("Edit").top, bounds("Save and scan another").top)
        assertEquals(bounds("Edit").width.value, bounds("Save and scan another").width.value, absoluteTolerance = 1f)
    }

    @Test
    fun `buttons whose labels wouldn't fit stack at full width`() {
        show(width = 240.dp)

        assertTrue(bounds("Save and scan another").top > bounds("Edit").bottom)
        assertEquals(bounds("Edit").width, bounds("Save and scan another").width)
    }

    @Test
    fun `a reversed stack puts the last button on top`() {
        show(width = 240.dp, isStackReversed = true)

        assertTrue(bounds("Edit").top > bounds("Save and scan another").bottom)
    }
}
