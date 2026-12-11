package com.gardeningapp.ui.theme

import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertTrue

class TypographyTest {
    @Test
    fun `every typography style is bold or lighter`() {
        val styles = with(GardenTypography) {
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
