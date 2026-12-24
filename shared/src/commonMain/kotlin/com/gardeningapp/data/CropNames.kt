package com.gardeningapp.data

import java.text.Normalizer
import java.util.Locale

/** Normalization rules for user-typed crop and variety names. */
object CropNames {
    private val whitespace = Regex("\\s+")
    private val marks = Regex("\\p{Mn}+")

    /** Display form: trimmed, with internal runs of whitespace collapsed to one space. */
    fun clean(raw: String): String = raw.trim().replace(whitespace, " ")

    /** Matching key: the display form, case-folded. "Tomato" and " tomato " share a key. */
    fun key(raw: String): String = clean(raw).lowercase(Locale.ROOT)

    /** Whether any word of [name] starts with [typed], ignoring case and accents. Blank [typed] matches all. */
    fun matchesWordStart(name: String, typed: String): Boolean =
        " ${unaccented(key(name))}".contains(" ${unaccented(key(typed))}")

    private fun unaccented(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD).replace(marks, "")

    /** Variety is optional: blank input becomes null. */
    fun cleanVariety(raw: String?): String? = raw?.let(::clean)?.takeIf { it.isNotEmpty() }
}
