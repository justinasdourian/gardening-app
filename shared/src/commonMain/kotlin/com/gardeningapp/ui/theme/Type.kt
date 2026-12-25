package com.gardeningapp.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.gabarito_bold
import com.gardeningapp.shared.resources.gabarito_medium
import com.gardeningapp.shared.resources.gabarito_regular
import com.gardeningapp.shared.resources.gabarito_semibold
import org.jetbrains.compose.resources.Font

private val Material = Typography()

/** Gabarito in every Material slot, with the design system's roles in the slots that carry them. */
@Composable
internal fun gardenTypography(): Typography {
    // Shared fonts load only in a composable.
    val gabarito = FontFamily(
        Font(Res.font.gabarito_regular, FontWeight.Normal),
        Font(Res.font.gabarito_medium, FontWeight.Medium),
        Font(Res.font.gabarito_semibold, FontWeight.SemiBold),
        Font(Res.font.gabarito_bold, FontWeight.Bold),
    )
    return remember(gabarito) { typography(gabarito) }
}

private fun typography(gabarito: FontFamily) = Typography(
    displayLarge = Material.displayLarge.with(gabarito),
    displayMedium = Material.displayMedium.with(gabarito),
    displaySmall = Material.displaySmall.with(gabarito),
    // Screen title.
    headlineLarge = Material.headlineLarge.with(gabarito).copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
    headlineMedium = Material.headlineMedium.with(gabarito),
    // Crop name.
    headlineSmall = Material.headlineSmall.with(gabarito).copy(fontSize = 26.sp, fontWeight = FontWeight.Bold),
    titleLarge = Material.titleLarge.with(gabarito),
    // Variety.
    titleMedium = Material.titleMedium.with(gabarito).copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
    titleSmall = Material.titleSmall.with(gabarito),
    // Body.
    bodyLarge = Material.bodyLarge.with(gabarito).copy(fontSize = 16.sp, fontWeight = FontWeight.Normal),
    // Detail.
    bodyMedium = Material.bodyMedium.with(gabarito).copy(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = Material.bodySmall.with(gabarito),
    // Button.
    labelLarge = Material.labelLarge.with(gabarito).copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    // Field label.
    labelMedium = Material.labelMedium.with(gabarito).copy(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    labelSmall = Material.labelSmall.with(gabarito),
)

private fun TextStyle.with(gabarito: FontFamily) = copy(fontFamily = gabarito, letterSpacing = 0.sp)
