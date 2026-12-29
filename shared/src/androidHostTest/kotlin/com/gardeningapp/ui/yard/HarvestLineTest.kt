package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HarvestLineTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val since = "Harvesting since Nov 22, 2025"
    private val last = "Last harvest 12 days ago"

    private fun show(width: Dp) {
        composeRule.setContent {
            GardenTheme { HarvestLine(since, last, Modifier.width(width)) }
        }
    }

    private fun bounds(text: String) = composeRule.onNodeWithText(text).getBoundsInRoot()

    @Test
    @Config(qualifiers = "w700dp")
    fun `with room for both, a dot separates them on one line`() {
        show(width = 600.dp)

        composeRule.onNodeWithText("·").assertIsDisplayed()
        assertTrue(bounds(last).left > bounds(since).right)
    }

    @Test
    fun `when they wrap, the second line starts with no dot`() {
        show(width = 250.dp)

        composeRule.onNodeWithText("·").assertIsNotDisplayed()
        assertTrue(bounds(last).top >= bounds(since).bottom)
        assertTrue(bounds(last).left == 0.dp)
    }
}
