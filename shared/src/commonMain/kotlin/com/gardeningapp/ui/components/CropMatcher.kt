package com.gardeningapp.ui.components

import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.min

/**
 * Which drawing a crop and variety get. The rules, in order:
 * 1. The crop's own words pick a crop family. The longest known name at the end of the crop wins ("Sweet pea" beats
 *    "Pea"). A misspelled crop finds the closest name, if one family is clearly closest: one slip under 8 letters,
 *    two from 8 up. Two swapped letters are one slip.
 * 2. Within that family, the longest known name inside the variety (or the rest of the crop) picks the drawing.
 * 3. Failing that, a color word in the variety picks the family's drawing in that color. Failing that, the plain crop.
 */
internal class CropMatcher(drawings: List<CropArt>) {
    private class Phrase(val text: String, val art: CropArt)

    private val labels = drawings.associateWith { normalized(it.name) }
    private val families: Map<String, List<Phrase>> = drawings.groupBy(CropArt::family).mapValues { (_, members) ->
        members.flatMap { art -> art.matches.map { Phrase(normalized(it), art) } }
    }

    // Plain drawings come first, so a name several drawings share means the plain one.
    private val byPhrase: Map<String, List<Phrase>> = drawings
        .flatMap { art -> art.matches.map { Phrase(normalized(it), art) } }
        .sortedByDescending { it.art.isPlain }
        .groupBy(Phrase::text)

    fun match(cropName: String, variety: String): CropArt? {
        val words = normalized(cropName).split(' ')
        val named = normalized(variety)
        var rest = ""
        var hit: Phrase? = null
        // The longest known name at the end of the crop, then at its start.
        for (start in words.indices) {
            hit = known(words.drop(start).joinToString(" "))
            rest = words.take(start).joinToString(" ")
            if (hit != null) break
        }
        var end = words.size - 1
        while (hit == null && end > 0) {
            hit = known(words.take(end).joinToString(" "))
            rest = words.drop(end).joinToString(" ")
            end--
        }
        if (hit == null) {
            hit = guess(words.joinToString(" "))
            rest = ""
        }
        return hit?.let { subtype(it, named, rest) }
    }

    /** The drawing [name] means, or null when it is unknown or could be more than one family. */
    private fun known(name: String): Phrase? {
        val phrases = byPhrase[name] ?: return null
        return phrases.firstOrNull { labels[it.art] == name }
            ?: phrases.first().takeIf { first ->
                first.art.isPlain || phrases.all { it.art.family == first.art.family }
            }
    }

    private fun subtype(hit: Phrase, variety: String, rest: String): CropArt {
        val family = families.getValue(hit.art.family)
        val noun = labels.getValue(hit.art).substringAfterLast(' ')
        for (text in listOf(variety, rest, "$rest ${hit.text}")) {
            val best = family.filter {
                it.text.isNotEmpty() && " ${it.text} " in " $text "
            }.maxByOrNull { it.text.length }
            // A plain name in the variety ("Black Beauty") never outranks a more specific crop.
            val isPlainOverSpecific = best != null && text == variety && best.art.isPlain &&
                best.art !== hit.art && !hit.art.isPlain
            if (best != null && !isPlainOverSpecific) return best.art
            colored(family, noun, text)?.let { return it }
        }
        return hit.art
    }

    /** The family's drawing whose name starts with a color word in [text], such as "Red pepper". */
    private fun colored(family: List<Phrase>, noun: String, text: String): CropArt? =
        text.split(' ').mapNotNull(COLORS::get).firstNotNullOfOrNull { color ->
            family.firstOrNull {
                val label = labels.getValue(it.art).split(' ')
                label.first() == color && noun in label
            }?.art
        }

    /** The closest known spelling of a misspelled crop, if one family is clearly closest. */
    private fun guess(name: String): Phrase? {
        if (name.length < MIN_GUESS_LENGTH) return null
        var closest = mutableListOf<Phrase>()
        var distance = if (name.length < LONG_NAME) 1 else 2
        for ((text, phrases) in byPhrase) {
            val phrase = phrases.first()
            // Short names of subtypes are too easy to hit by accident.
            val isTooShort =
                text.length < MIN_PHRASE_LENGTH || (!phrase.art.isPlain && text.length < MIN_SUBTYPE_LENGTH)
            if (isTooShort || text.first() != name.first() || abs(text.length - name.length) > distance) continue
            val edits = edits(name, text)
            if (edits < distance) {
                distance = edits
                closest = mutableListOf(phrase)
            } else if (edits == distance) {
                closest += phrase
            }
        }
        return closest.firstOrNull()?.takeIf { closest.map { phrase -> phrase.art.family }.distinct().size == 1 }
    }

    private companion object {
        const val MIN_GUESS_LENGTH = 5
        const val LONG_NAME = 8
        const val MIN_PHRASE_LENGTH = 4
        const val MIN_SUBTYPE_LENGTH = 7

        val COLORS = listOf(
            "red", "orange", "yellow", "purple", "white", "green", "black", "blue", "pink", "rainbow", "striped",
            "chocolate",
        ).associateWith { it } +
            mapOf(
                "golden" to "yellow",
                "gold" to "yellow",
                "violet" to "purple",
                "scarlet" to "red",
                "crimson" to "red",
            )

        val IGNORED = Regex("[\\u0300-\\u036f'’.®™]")
        val SEPARATORS = Regex("[^a-z0-9]+")

        /** [name] without case, accents or punctuation, each word made singular. */
        fun normalized(name: String): String = Normalizer.normalize(name, Normalizer.Form.NFD)
            .replace(IGNORED, "")
            .lowercase()
            .replace(SEPARATORS, " ")
            .trim()
            .split(' ')
            .joinToString(" ", transform = ::singular)

        fun singular(word: String): String = when {
            word.length > 3 && word.endsWith("ies") && !word.endsWith("ookies") -> word.dropLast(3) + "y"
            listOf("toes", "shes", "ches", "xes").any(word::endsWith) -> word.dropLast(2)
            word.length > 3 && word.endsWith("s") && word[word.length - 2] !in "su" -> word.dropLast(1)
            else -> word
        }

        /** The slips between two words: letters added, dropped or changed, and neighbors swapped. */
        fun edits(from: String, to: String): Int {
            val table = Array(from.length + 1) { IntArray(to.length + 1) }
            for (j in 0..to.length) table[0][j] = j
            for (i in 1..from.length) {
                table[i][0] = i
                for (j in 1..to.length) {
                    val change = if (from[i - 1] == to[j - 1]) 0 else 1
                    var best = min(min(table[i][j - 1], table[i - 1][j]) + 1, table[i - 1][j - 1] + change)
                    val isSwap = i > 1 && j > 1 && from[i - 1] == to[j - 2] && from[i - 2] == to[j - 1]
                    if (isSwap) best = min(best, table[i - 2][j - 2] + 1)
                    table[i][j] = best
                }
            }
            return table[from.length][to.length]
        }
    }
}
