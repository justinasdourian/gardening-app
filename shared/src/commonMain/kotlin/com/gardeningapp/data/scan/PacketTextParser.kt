package com.gardeningapp.data.scan

import com.gardeningapp.data.DayRange
import com.gardeningapp.data.SeedRepository

private val packedFor = Regex("\\bpa\\w{2,5}\\s*for:?\\s*(\\d{4}|\\d{2})\\b", RegexOption.IGNORE_CASE)
private val packedOn = Regex("packed\\s*on:?.{0,30}?\\d{1,2}/\\d{1,2}/(\\d{4}|\\d{2})\\b", RegexOption.IGNORE_CASE)
private val sellBy = Regex("sell\\s*by:?.{0,30}?(?:\\d{1,2}/)?\\d{1,2}/(\\d{4}|\\d{2})\\b", RegexOption.IGNORE_CASE)
private val seedCount = Regex("(?<![\\d./-])(\\d{2,5})\\s*seeds\\b(?!\\s*(?:every|per))", RegexOption.IGNORE_CASE)
private val minimumCount = Regex("\\bmin\\.? (\\d{2,4})\\b", RegexOption.IGNORE_CASE)
private val daysLine = Regex("^(\\d{2,3}(?:-\\d{2,3})?) DAYS\\.?$", RegexOption.IGNORE_CASE)
private val daysOpening = Regex("^(\\d{2,3}(?:-\\d{2,3})?) days\\. ", RegexOption.IGNORE_CASE)

// "Brussels Sprouts" is a crop, not a germination time.
private val germination = Regex("germinat|emerge|(?<!brussels )sprout", RegexOption.IGNORE_CASE)
private val harvestCaption = Regex("^(?:days to )?harvest$", RegexOption.IGNORE_CASE)
private val bareDays = Regex("^\\d{2,3}(?:-\\d{2,3})?$")
private val readyIn = Regex(
    "(?:ready|matures?|harvest)[^.]{0,30}?(\\d{2,3}(?:-\\d{2,3})?) days|(\\d{2,3}(?:-\\d{2,3})?) days to (?:maturity|harvest)",
    RegexOption.IGNORE_CASE,
)
private val sunToShade = Regex("full sun (?:to|or) part(?:ial)? (?:shade|sun)", RegexOption.IGNORE_CASE)
private val lightValue = Regex("\\bfull\\s*/\\s*part\\b", RegexOption.IGNORE_CASE)
private val hours = Regex("(\\d+-\\d+)\\s*(?:hrs|hours)", RegexOption.IGNORE_CASE)

/**
 * Turns the recognized text of a packet's front and back into a [ScannedPacket]. [knownCrops] and
 * [knownVarieties], listed under each crop's `CropNames.key`, are the gardener's own names. A year outside [years] is a misread, so
 * it is left out.
 */
class PacketTextParser(
    private val years: IntRange,
    knownCrops: List<String> = emptyList(),
    private val knownVarieties: Map<String, List<String>> = emptyMap(),
) {
    private val names = CropAndVariety(knownCrops)

    fun parse(front: List<OcrLine>, back: List<OcrLine>): ScannedPacket {
        val frontLines = front.normalized()
        val backLines = back.normalized()
        // The back first: it holds the growing info, and only it prints the packed-for year.
        val text = backLines.joined() + " " + frontLines.joined()
        val name = names.find(frontLines, backLines, knownVarieties)
        fun value(field: PrintedField): String? = backLines.valueFor(field) ?: frontLines.valueFor(field)
        val emerge = value(PrintedField.EMERGE)?.let(DayRange::parse)

        // A bare "10-14 days" can just as well be how long the seed takes to come up.
        fun isMaturity(days: String) = DayRange.parse(days) != emerge
        val maturity = headline(frontLines)?.takeIf(::isMaturity)
            ?: value(PrintedField.MATURITY)
            ?: readyIn.find(text)?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() }
            ?: (opening(backLines) ?: opening(frontLines))?.takeIf(::isMaturity)
        return ScannedPacket(
            source = source(frontLines.joined()) ?: scattered(frontLines.joined()) ?: source(backLines.joined()),
            crop = name.crop,
            variety = name.variety,
            year = year(text),
            seedCount = (seedCount.find(text) ?: minimumCount.find(text))?.groupValues?.get(1)?.toInt()
                ?.takeIf { it in SeedRepository.SEED_COUNT_RANGE },
            daysToMaturity = maturity?.let(DayRange::parse),
            daysToEmerge = emerge,
            plantingDepth = value(
                PrintedField.DEPTH,
            )?.let(::withFractionSymbols)?.take(SeedRepository.MAX_GROWING_TEXT_LENGTH),
            spacing = value(
                PrintedField.SPACING,
            )?.let(::withFractionSymbols)?.take(SeedRepository.MAX_GROWING_TEXT_LENGTH),
            notes = notes(value(PrintedField.ROW), sun(text)),
        )
    }

    /** The year [lines] say the seed was packed for, or null. Lets a caller decide whether to read again. */
    fun year(lines: List<OcrLine>): Int? = year(lines.normalized().joined())

    /** The front names the brand. The back may name a parent company instead. */
    private fun source(text: String): String? {
        val squashed = text.replace(" ", "").lowercase()
        return PacketNames.seedHouses.entries
            .firstOrNull { squashed.contains(it.key.replace(" ", "")) }
            ?.value
    }

    /** A logo sets the words of a name apart, so take them wherever they are on the front. */
    private fun scattered(front: String): String? {
        val words = front.lowercase().split(Regex("[^a-z']+"))
        return PacketNames.seedHouses.entries
            .firstOrNull { house -> house.key.split(' ').all { part -> words.any { it.startsWith(part) } } }
            ?.value
    }

    /** Some fronts print the days to maturity alone: "60 DAYS", or a number over the word "Harvest". */
    private fun headline(front: List<OcrLine>): String? = front.firstDaysMatching(daysLine) ?: front
        .filter { harvestCaption.matches(it.text) }
        .firstNotNullOfOrNull { caption -> front.firstOrNull { it.isNumberOver(caption) }?.text }

    private fun OcrLine.isNumberOver(caption: OcrLine): Boolean = bareDays.matches(text) &&
        left < caption.right && right > caption.left && caption.top - bottom in -height / 2..height * 2

    /** Some descriptions open with it: "80 days. A beloved spice pepper". */
    private fun opening(lines: List<OcrLine>): String? = lines.firstDaysMatching(daysOpening)

    /** The first days [pattern] finds, skipping a line that it or the line above says is about germination. */
    private fun List<OcrLine>.firstDaysMatching(pattern: Regex): String? = indices.firstNotNullOfOrNull { index ->
        val isGermination = subList(maxOf(0, index - 1), index + 1).any { germination.containsMatchIn(it.text) }
        if (isGermination) null else pattern.find(this[index].text)?.groupValues?.get(1)
    }

    /** "Packed for" is the growing season. A sell-by date can fall a year earlier or later. */
    private fun year(text: String): Int? {
        val match = packedFor.find(text) ?: packedOn.find(text) ?: sellBy.find(text) ?: return null
        val digits = match.groupValues[1]
        val year = if (digits.length == 2) CENTURY + digits.toInt() else digits.toInt()
        return year.takeIf { it in years }
    }

    /** Printed in the packet's own terms, for the Notes field. */
    private fun notes(rowSpacing: String?, sun: String?): String? =
        listOfNotNull(rowSpacing?.let { "Row spacing: $it" }, sun).joinToString("\n").ifEmpty { null }

    private fun sun(text: String): String? {
        val range = hours.find(text)?.groupValues?.get(1)
        return when {
            range != null && text.contains("full sun", ignoreCase = true) -> "Full sun, $range hrs"
            sunToShade.containsMatchIn(text) -> "Full sun to part shade"
            lightValue.containsMatchIn(text) -> "Full/part"
            text.contains("full sun", ignoreCase = true) -> "Full sun"
            Regex("\\blight\\b.{0,20}\\bfull\\b", RegexOption.IGNORE_CASE).containsMatchIn(text) -> "Full"
            else -> null
        }
    }

    private companion object {
        const val CENTURY = 2000
    }
}
