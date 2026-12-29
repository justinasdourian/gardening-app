package com.gardeningapp.ui.todo

import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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
        val state = TodoPreviewData.state
        val single = state.sections.flatMap { it.lines }.first { !it.isGroup }

        composeRule.setContent {
            GardenTheme { TodoScreen(state.copy(openKey = single.key), TodoCallbacks.None) }
        }

        val pixels = composeRule.onNodeWithContentDescription("Done: Music Garlic").captureToImage().toPixelMap()
        val filled = (0 until pixels.width).sumOf { x ->
            (0 until pixels.height).count { y -> pixels[x, y] == GardenColorScheme.primary }
        }
        assertTrue(filled < pixels.width * pixels.height / 2)
    }
}
