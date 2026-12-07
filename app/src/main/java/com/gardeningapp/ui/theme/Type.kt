package com.gardeningapp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gardeningapp.R

private val Gabarito = FontFamily(
    Font(R.font.gabarito_regular, FontWeight.Normal),
    Font(R.font.gabarito_medium, FontWeight.Medium),
    Font(R.font.gabarito_semibold, FontWeight.SemiBold),
    Font(R.font.gabarito_bold, FontWeight.Bold),
    Font(R.font.gabarito_extrabold, FontWeight.ExtraBold),
)

private val Material = Typography()

/** Gabarito in every Material slot, with the design system's roles in the slots that carry them. */
internal val GardenTypography = Typography(
    displayLarge = Material.displayLarge.inGabarito(),
    displayMedium = Material.displayMedium.inGabarito(),
    displaySmall = Material.displaySmall.inGabarito(),
    // Screen title.
    headlineLarge = Material.headlineLarge.inGabarito().copy(fontSize = 32.sp, fontWeight = FontWeight.ExtraBold),
    headlineMedium = Material.headlineMedium.inGabarito(),
    // Crop name.
    headlineSmall = Material.headlineSmall.inGabarito().copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
    titleLarge = Material.titleLarge.inGabarito(),
    // Variety.
    titleMedium = Material.titleMedium.inGabarito().copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
    titleSmall = Material.titleSmall.inGabarito(),
    // Body.
    bodyLarge = Material.bodyLarge.inGabarito().copy(fontSize = 16.sp, fontWeight = FontWeight.Normal),
    // Detail.
    bodyMedium = Material.bodyMedium.inGabarito().copy(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = Material.bodySmall.inGabarito(),
    // Button.
    labelLarge = Material.labelLarge.inGabarito().copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    // Field label.
    labelMedium = Material.labelMedium.inGabarito().copy(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelSmall = Material.labelSmall.inGabarito(),
)

/** The crop's first letter on a square or crop tile. */
val CropInitialTextStyle = TextStyle(fontFamily = Gabarito, fontSize = 28.sp, fontWeight = FontWeight.Medium)

private fun TextStyle.inGabarito() = copy(fontFamily = Gabarito, letterSpacing = 0.sp)
