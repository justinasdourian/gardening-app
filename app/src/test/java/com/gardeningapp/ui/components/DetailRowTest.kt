package com.gardeningapp.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DetailRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a long label keeps a gap before its value at large font sizes`() {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f)) {
                GardenTheme { DetailRow(label = "Came out", value = "Dec 6, 2026") }
            }
        }

        val label = composeRule.onNodeWithText("Came out").getUnclippedBoundsInRoot()
        val value = composeRule.onNodeWithText("Dec 6, 2026").getUnclippedBoundsInRoot()

        assertTrue(value.left - label.right >= 8.dp, "label ends at ${label.right}, value starts at ${value.left}")
    }
}
