package com.gardeningapp.ui.components

import androidx.compose.ui.graphics.Color
import com.gardeningapp.data.CropNames
import java.util.Locale

/** One crop's drawing and the pale color of the square behind it. */
class CropArt(val name: String, val wash: Color, val layers: List<CropLayer>) {
    companion object {
        /** The side of the grid every drawing is laid out on. */
        const val GRID = 48f

        private val aliases = mapOf("courgette" to "zucchini")
        private val byName by lazy { cropDrawings.associateBy { CropNames.key(it.name) } }

        /**
         * The drawing for a crop the user named, or null for one that gets a letter seal. Tries the
         * whole name, then its last word ("Cherry tomato"), each also as a plural ("Peas").
         */
        fun forName(cropName: String): CropArt? {
            val key = CropNames.key(cropName)
            return listOf(key, key.substringAfterLast(' '))
                .flatMap(::singulars)
                .firstNotNullOfOrNull { byName[aliases[it] ?: it] }
        }

        private fun singulars(word: String): List<String> = listOfNotNull(
            word,
            word.removeSuffix("s"),
            word.removeSuffix("es"),
            word.takeIf { it.endsWith("ies") }?.let { it.removeSuffix("ies") + "y" },
        )
    }
}

/** The letter stamped on the seal of a crop with no drawing: its first character, uppercased. */
fun sealLetter(cropName: String): String {
    val name = CropNames.clean(cropName)
    if (name.isEmpty()) return ""
    // A whole code point, so a name that starts with an emoji isn't split in half.
    return name.substring(0, name.offsetByCodePoints(0, 1)).uppercase(Locale.getDefault())
}
