package com.gardeningapp.proof

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.gabarito_bold
import com.gardeningapp.shared.resources.gabarito_regular
import org.jetbrains.compose.resources.Font

internal val Soil = Color(0xFFE7D7BF)
internal val Cedar = Color(0xFF8B5A2B)

private val Colors = lightColorScheme(
    primary = Color(0xFF6B2D4A),
    onPrimary = Color.White,
    background = Color.White,
    onBackground = Color(0xFF2A1A22),
    surface = Color.White,
    onSurface = Color(0xFF2A1A22),
)

/** The few parts of the app's theme that the proof screen needs. */
@Composable
internal fun ProofTheme(content: @Composable () -> Unit) {
    val gabarito = FontFamily(
        Font(Res.font.gabarito_regular, FontWeight.Normal),
        Font(Res.font.gabarito_bold, FontWeight.Bold),
    )
    val material = Typography()
    MaterialTheme(
        colorScheme = Colors,
        typography = Typography(
            headlineLarge = material.headlineLarge.copy(fontFamily = gabarito, fontWeight = FontWeight.Bold),
            bodyLarge = material.bodyLarge.copy(fontFamily = gabarito),
            labelLarge = material.labelLarge.copy(fontFamily = gabarito, fontWeight = FontWeight.Bold),
        ),
        content = content,
    )
}
