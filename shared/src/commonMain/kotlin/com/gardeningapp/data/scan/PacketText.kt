package com.gardeningapp.data.scan

import java.text.Normalizer

private val misreadHalf = Regex("(?<![A-Za-z])[Il|]/(\\d)")
private val misreadQuarter = Regex("(?<![A-Za-z])[Il|]14(?=\")")
private val accents = Regex("\\p{Mn}+")
private val fractions = mapOf("½" to "1/2", "¼" to "1/4", "¾" to "3/4", "⅛" to "1/8", "⅓" to "1/3")
private val rangeWord = Regex("(?<=\\d[\"']?)\\s+to\\s+(?=\\d)", RegexOption.IGNORE_CASE)
private val spacedDash = Regex("(?<=[\\d\"'])\\s*[-–—]\\s*(?=\\d)")

/**
 * The text with accents stripped and the typography OCR varies on (curly quotes, unicode fractions, dashes,
 * "6 to 8") made uniform, so one pattern covers every packet.
 */
internal fun normalizePacketText(raw: String): String {
    var text = raw
    for ((symbol, plain) in fractions) text = text.replace(symbol, plain)
    text = Normalizer.normalize(text, Normalizer.Form.NFD).replace(accents, "")
    text = text.replace('“', '"').replace('”', '"').replace('″', '"').replace('’', '\'').replace('′', '\'')
    // A slash or a leading 1 read as a letter: "I/2" and "I14" for 1/2 and 1/4.
    text = text.replace(misreadHalf, "1/$1").replace(misreadQuarter, "1/4")
    return text.replace(rangeWord, "-").replace(spacedDash, "-")
}

private val commonFractions = mapOf("1/4" to "¼", "1/2" to "½", "3/4" to "¾")
private val plainFraction = Regex("(?<![\\d/])(?:1/4|1/2|3/4)(?![\\d/])")
private val wholeBeforeFraction = Regex("(?<=\\d)[ -](?=[¼½¾])")

/** A scanned depth or spacing with ¼, ½ and ¾ as one character each, as the form's examples write them. */
internal fun withFractionSymbols(value: String): String = plainFraction
    .replace(value) { commonFractions.getValue(it.value) }
    // "1-1/4" is one and a quarter, not a range.
    .replace(wholeBeforeFraction, "")

/** The lines with their text normalized. */
internal fun List<OcrLine>.normalized(): List<OcrLine> = map { it.copy(text = normalizePacketText(it.text)) }

/** All lines as one string, for patterns that may wrap across lines. */
internal fun List<OcrLine>.joined(): String = joinToString(" ") { it.text }
