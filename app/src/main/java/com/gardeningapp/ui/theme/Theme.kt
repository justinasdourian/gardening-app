package com.gardeningapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * The app's theme: a fixed light palette from the approved mockup. The wood, soil and crop
 * tints are designed against it, so v1 has no dynamic color or dark mode.
 */
@Composable
fun GardenTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = GardenColorScheme, typography = GardenTypography, content = content)
}

/** Theme values that Material's [MaterialTheme] doesn't cover. */
object GardenTheme {
    val colors: GardenColors = DefaultGardenColors
}
