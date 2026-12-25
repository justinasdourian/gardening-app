package com.gardeningapp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TypographyTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `every typography style is bold or lighter`() {
        lateinit var typography: Typography

        compose.setContent { typography = gardenTypography() }
        compose.waitForIdle()

        val styles = with(typography) {
            listOf(
                displayLarge, displayMedium, displaySmall,
                headlineLarge, headlineMedium, headlineSmall,
                titleLarge, titleMedium, titleSmall,
                bodyLarge, bodyMedium, bodySmall,
                labelLarge, labelMedium, labelSmall,
            )
        }
        styles.forEach { style ->
            val weight = style.fontWeight ?: FontWeight.Normal
            assertTrue(weight <= FontWeight.Bold, "Style weight is ${weight.weight}")
        }
    }
}
