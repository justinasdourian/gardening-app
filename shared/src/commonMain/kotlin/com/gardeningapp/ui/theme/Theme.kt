package com.gardeningapp.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GardenShapes = Shapes(
    // Fields.
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(14.dp),
    // Cards and large cards.
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(18.dp),
    // Sheet tops.
    extraLarge = RoundedCornerShape(26.dp),
)

/**
 * The app's theme: the fixed light Heirloom look from docs/design-system.md. The wood, soil and
 * crop colors are designed against it, so there is no dynamic color or dark mode yet.
 */
@Composable
fun GardenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GardenColorScheme,
        typography = gardenTypography(),
        shapes = GardenShapes,
        content = content,
    )
}

/** Theme values that Material's [MaterialTheme] doesn't cover. */
object GardenTheme {
    val colors: GardenColors = DefaultGardenColors
}
