package com.gardeningapp.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Palette from the approved bed grid mockup.
internal val GardenColorScheme = lightColorScheme(
    primary = Color(0xFF3B6939),
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFCDE8C4),
    onSecondaryContainer = Color(0xFF0B2009),
    background = Color(0xFFF8FAF2),
    onBackground = Color(0xFF1A1C18),
    surface = Color(0xFFF8FAF2),
    onSurface = Color(0xFF1A1C18),
    surfaceContainerLow = Color(0xFFEEF2E8),
    surfaceContainer = Color(0xFFEEF2E8),
    surfaceContainerHigh = Color(0xFFEEF2E8),
    surfaceContainerHighest = Color(0xFFEEF2E8),
    onSurfaceVariant = Color(0xFF43483F),
    outline = Color(0xFF73796E),
    error = Color(0xFFA4161A),
)

internal val DefaultGardenColors = GardenColors(
    bedFrame = Color(0xFF6B4F3A),
    soil = Color(0xFFDCCBB3),
    selectedSquare = Color(0xFF1B5E20),
    mapDot = Color(0xFFC9CFC0),
    editMapBackground = Color(0xFFF1F4EA),
    editMapDot = Color(0xFF9AA392),
    editHeader = Color(0xFFE3EBDA),
    noticeContainer = Color(0xFFFFDDB3),
    noticeContent = Color(0xFF2A1800),
    cropTints = listOf(
        CropTint(container = Color(0xFFCDE8C4), content = Color(0xFF0B2009)),
        CropTint(container = Color(0xFFD3E4F5), content = Color(0xFF0D2E4D)),
        CropTint(container = Color(0xFFF5D7E1), content = Color(0xFF4F1028)),
        CropTint(container = Color(0xFFE3DAF4), content = Color(0xFF2E1A5C)),
        CropTint(container = Color(0xFFF1E9B5), content = Color(0xFF3D3500)),
        CropTint(container = Color(0xFFC9EAE3), content = Color(0xFF0A3A33)),
        CropTint(container = Color(0xFFF6D9CB), content = Color(0xFF4E1C08)),
        CropTint(container = Color(0xFFE1E6C3), content = Color(0xFF2C3300)),
    ),
)
