package com.gardeningapp.ui.todo

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.gardeningapp.ui.theme.GardenColorScheme
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "xxhdpi")
class TodoActionsColorTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `done, edit and delete are white tiles that differ only in the color of their content`() {
        open(isGroup = false)

        assertTile(button("Done: Music Garlic"), GardenTheme.colors.done)
        assertTile(button("Edit: Music Garlic"), GardenColorScheme.onSurface)
        assertTile(button("Delete: Music Garlic"), GardenColorScheme.error)
    }

    @Test
    fun `the button that marks a group done is white with a green label`() {
        open(isGroup = true)

        assertTile(composeRule.onNodeWithText("Mark 2 done"), GardenTheme.colors.done)
    }

    private fun button(description: String) = composeRule.onNodeWithContentDescription(description)

    private fun open(isGroup: Boolean) {
        val state = TodoPreviewData.state
        val line = state.sections.flatMap { it.lines }.first { it.isGroup == isGroup }
        composeRule.setContent {
            GardenTheme { TodoScreen(state.copy(openKey = line.key), TodoCallbacks.None) }
        }
    }

    /** White inside with no outline along any side, and something drawn in [content]. */
    private fun assertTile(button: SemanticsNodeInteraction, content: Color) {
        val pixels = button.captureToImage().toPixelMap()
        val middleOfEachSide = listOf(
            pixels[pixels.width / 2, pixels.sideInset()],
            pixels[pixels.width / 2, pixels.height - 1 - pixels.sideInset()],
            pixels[0, pixels.height / 2],
            pixels[pixels.width - 1, pixels.height / 2],
        )
        assertEquals(List(4) { GardenColorScheme.surface }, middleOfEachSide)
        assertTrue(pixels.has(content))
    }

    // A button's touch target can be taller than what it draws, so step in to the first pixel that isn't the panel.
    private fun PixelMap.sideInset(): Int = (0 until height / 2).first {
        this[width / 2, it] !=
            GardenTheme.colors.quietPanel
    }

    private fun PixelMap.has(color: Color): Boolean =
        (0 until width).any { x -> (0 until height).any { y -> this[x, y] == color } }
}
