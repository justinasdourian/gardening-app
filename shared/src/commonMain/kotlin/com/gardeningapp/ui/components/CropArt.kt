package com.gardeningapp.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.toUpperCase
import com.gardeningapp.data.CropNames
import com.gardeningapp.data.takeCodePoints

/**
 * One drawing and the pale color of the square behind it. Every drawing of a [family] is the same kind of crop, and
 * the plain one ([isPlain]) stands for the crop when no variety picks another. [matches] are the names that find it.
 */
class CropArt(
    val name: String,
    val family: String,
    val isPlain: Boolean,
    val matches: List<String>,
    val wash: Color,
    val layers: List<CropLayer>,
) {
    companion object {
        /** The side of the grid every drawing is laid out on. */
        const val GRID = 48f
    }
}

/** The letter stamped on the seal of a crop with no drawing: its first character, uppercased. */
// Locale.current is the only way to reach the phone's language outside composition, where the harvest pop draws.
@Suppress("DEPRECATION")
fun sealLetter(cropName: String): String {
    // A whole code point, so a name that starts with an emoji isn't split in half.
    return CropNames.clean(cropName).takeCodePoints(1).toUpperCase(Locale.current)
}
