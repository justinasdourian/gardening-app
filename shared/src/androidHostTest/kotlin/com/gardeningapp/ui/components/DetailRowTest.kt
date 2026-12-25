package com.gardeningapp.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DetailRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(fontScale: Float) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                GardenTheme { DetailRow(label = "Came out", value = "Dec 6, 2026") }
            }
        }
    }

    private fun bounds(text: String) = composeRule.onNodeWithText(text).getUnclippedBoundsInRoot()

    @Test
    fun `the value sits beside its label in a shared column`() {
        show(fontScale = 1f)

        assertEquals(bounds("Came out").left + 128.dp, bounds("Dec 6, 2026").left)
    }

    @Test
    fun `the value sits under its label at large font sizes`() {
        show(fontScale = 2f)

        assertEquals(bounds("Came out").left, bounds("Dec 6, 2026").left)
        assertTrue(bounds("Dec 6, 2026").top >= bounds("Came out").bottom)
    }
}
