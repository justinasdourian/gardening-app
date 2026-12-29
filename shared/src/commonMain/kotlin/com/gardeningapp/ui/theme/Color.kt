package com.gardeningapp.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// The Heirloom palette from docs/design-system.md, named for heirloom tomatoes.
private val Paper = Color(0xFFFFFFFF)
private val Blush = Color(0xFFFFF7F3)
private val BlushDot = Color(0xFFF3DED5)
private val Husk = Color(0xFFF4EAE6)
private val Ink = Color(0xFF2A1A22)
private val PlumGray = Color(0xFF5E4D56)
private val Roma = Color(0xFFD63A22)
private val CherokeePurple = Color(0xFF6B2D4A)
private val Brandywine = Color(0xFFE8708A)
private val BrandywineTag = Color(0xFFFCE0E6)
private val BrandywineText = Color(0xFF8A1F3C)
private val Cedar = Color(0xFF8B5A2B)
private val CedarLip = Color(0xFF6A4320)
private val GreenZebra = Color(0xFFA8C66C)
private val GreenZebraTag = Color(0xFFEAF3D9)
private val GreenZebraText = Color(0xFF3D5A12)
private val CalyxGreen = Color(0xFF5E8F2A)
private val Sungold = Color(0xFFF6A623)
private val Soil = Color(0xFFE7D7BF)

internal val GardenColorScheme = lightColorScheme(
    primary = CherokeePurple,
    onPrimary = Paper,
    primaryContainer = BrandywineTag,
    onPrimaryContainer = BrandywineText,
    inversePrimary = Brandywine,
    secondary = CherokeePurple,
    onSecondary = Paper,
    secondaryContainer = BrandywineTag,
    onSecondaryContainer = BrandywineText,
    tertiary = CherokeePurple,
    onTertiary = Paper,
    tertiaryContainer = BrandywineTag,
    onTertiaryContainer = BrandywineText,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Husk,
    onSurfaceVariant = PlumGray,
    // White paper stays white: no tonal tint on raised surfaces.
    surfaceTint = Paper,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    surfaceContainerLowest = Paper,
    // Material's role for sheets, which are paper.
    surfaceContainerLow = Paper,
    surfaceContainer = Husk,
    // Material's role for dialogs and the date picker, which are paper too.
    surfaceContainerHigh = Paper,
    surfaceContainerHighest = Husk,
    outline = PlumGray,
    outlineVariant = BlushDot,
    error = Roma,
    onError = Paper,
)

internal val DefaultGardenColors = GardenColors(
    bedFrame = Cedar,
    bedLip = CedarLip,
    roma = Roma,
    greenZebra = GreenZebra,
    growingTag = GreenZebraTag,
    onGrowingTag = GreenZebraText,
    calyx = CalyxGreen,
    done = GreenZebraText,
    noticeIcon = Sungold,
    soil = Soil,
    selectedSquare = Ink,
    mapBackground = Blush,
    quietPanel = Blush,
    mapDot = BlushDot,
    editMapBackground = Husk,
    editMapDot = Color(0xFFDCC6BC),
    editHeader = Color(0xFFF1E4EA),
    noticeContainer = Color(0xFFFFF0CC),
    noticeContent = Color(0xFF4A3000),
    placeholder = Color(0xFF9A8B93),
    cameraBackground = Color(0xFF15100F),
    onCamera = Paper,
    onCameraVariant = Color(0xFFD9CCD2),
)
