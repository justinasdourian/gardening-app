package com.gardeningapp.ui.todo

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.gardeningapp.ui.theme.GardenColorScheme
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TodoActionsFillTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the main action of an open line is not filled`() {
        open(isGroup = false)

        assertNotFilled(composeRule.onNodeWithContentDescription("Done: Music Garlic"))
    }

    @Test
    fun `the button that marks a group done is not filled`() {
        open(isGroup = true)

        assertNotFilled(composeRule.onNodeWithText("Mark 2 done"))
    }

    private fun open(isGroup: Boolean) {
        val state = TodoPreviewData.state
        val line = state.sections.flatMap { it.lines }.first { it.isGroup == isGroup }
        composeRule.setContent {
            GardenTheme { TodoScreen(state.copy(openKey = line.key), TodoCallbacks.None) }
        }
    }

    private fun assertNotFilled(button: SemanticsNodeInteraction) {
        val pixels = button.captureToImage().toPixelMap()
        val filled = (0 until pixels.width).sumOf { x ->
            (0 until pixels.height).count { y -> pixels[x, y] == GardenColorScheme.primary }
        }
        assertTrue(filled < pixels.width * pixels.height / 2)
    }
}
