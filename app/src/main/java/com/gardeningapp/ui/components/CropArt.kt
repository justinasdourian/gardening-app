package com.gardeningapp.ui.components

import androidx.compose.ui.graphics.Color
import com.gardeningapp.data.CropNames
import java.util.Locale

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
fun sealLetter(cropName: String): String {
    val name = CropNames.clean(cropName)
    if (name.isEmpty()) return ""
    // A whole code point, so a name that starts with an emoji isn't split in half.
    return name.substring(0, name.offsetByCodePoints(0, 1)).uppercase(Locale.getDefault())
}
