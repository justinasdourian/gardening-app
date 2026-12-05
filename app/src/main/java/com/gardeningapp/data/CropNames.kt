package com.gardeningapp.data

import java.util.Locale

/** Normalization rules for user-typed crop and variety names. */
object CropNames {
    private val whitespace = Regex("\\s+")

    /** Display form: trimmed, with internal runs of whitespace collapsed to one space. */
    fun clean(raw: String): String = raw.trim().replace(whitespace, " ")

    /** Matching key: the display form, case-folded. "Tomato" and " tomato " share a key. */
    fun key(raw: String): String = clean(raw).lowercase(Locale.ROOT)

    /** Variety is optional: blank input becomes null. */
    fun cleanVariety(raw: String?): String? = raw?.let(::clean)?.takeIf { it.isNotEmpty() }

    /** Escapes LIKE wildcards so user input matches literally. Pair with ESCAPE '\'. */
    fun escapeLike(raw: String): String =
        raw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
}
