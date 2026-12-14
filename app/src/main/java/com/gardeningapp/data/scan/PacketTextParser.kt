package com.gardeningapp.data.scan

private val packedFor = Regex("\\bpa\\w{2,5}\\s*for:?\\s*(\\d{4}|\\d{2})\\b", RegexOption.IGNORE_CASE)
private val packedOn = Regex("packed\\s*on:?.{0,30}?\\d{1,2}/\\d{1,2}/(\\d{4}|\\d{2})\\b", RegexOption.IGNORE_CASE)
private val sellBy = Regex("sell\\s*by:?.{0,30}?(?:\\d{1,2}/)?\\d{1,2}/(\\d{4}|\\d{2})\\b", RegexOption.IGNORE_CASE)
private val seedCount = Regex("(?<![\\d./-])(\\d{2,5})\\s*seeds\\b(?!\\s*(?:every|per))", RegexOption.IGNORE_CASE)
private val minimumCount = Regex("\\bmin\\.? (\\d{2,4})\\b", RegexOption.IGNORE_CASE)
private val daysLine = Regex("^(\\d{2,3}(?:-\\d{2,3})?) DAYS$", RegexOption.IGNORE_CASE)
private val netWeight =
    Regex("(?<![\\d./])(\\d+(?:\\.\\d+)?)\\s*(mg|gms?|grams?|g)(?=\\b|can)", RegexOption.IGNORE_CASE)
private val readyIn = Regex(
    "(?:ready|matures?|harvest)[^.]{0,30}?(\\d{2,3}(?:-\\d{2,3})?) days|(\\d{2,3}(?:-\\d{2,3})?) days to (?:maturity|harvest)",
    RegexOption.IGNORE_CASE,
)
private val sunToShade = Regex("full sun (?:to|or) part(?:ial)? (?:shade|sun)", RegexOption.IGNORE_CASE)
private val lightValue = Regex("\\bfull\\s*/\\s*part\\b", RegexOption.IGNORE_CASE)
private val hours = Regex("(\\d+-\\d+)\\s*(?:hrs|hours)", RegexOption.IGNORE_CASE)

/**
 * Turns the recognized text of a packet's front and back into draft form fields. [knownCrops] and
 * [knownVarieties] are the gardener's own names, preferred over guesses.
 */
class PacketTextParser(knownCrops: List<String> = emptyList(), private val knownVarieties: List<String> = emptyList()) {
    private val names = CropAndVariety(knownCrops)

    fun parse(front: List<OcrLine>, back: List<OcrLine>): PacketDraft {
        val frontLines = front.normalized()
        val backLines = back.normalized()
        // The back first: it holds the growing info, and only it prints the packed-for year.
        val text = backLines.joined() + " " + frontLines.joined()
        val name = names.find(frontLines, backLines, knownVarieties)
        fun value(field: GrowingField): String? = backLines.valueFor(field) ?: frontLines.valueFor(field)
        return PacketDraft(
            source = source(frontLines.joined()) ?: scattered(frontLines.joined()) ?: source(backLines.joined()),
            crop = name.crop,
            variety = name.variety,
            year = year(text),
            seedCount = (seedCount.find(text) ?: minimumCount.find(text))?.groupValues?.get(1),
            netWeight = weight(text),
            daysToMaturity =
                headline(frontLines) ?: value(GrowingField.MATURITY) ?: readyIn.find(text)?.groupValues?.drop(1)
                    ?.firstOrNull { it.isNotEmpty() },
            daysToEmerge = value(GrowingField.EMERGE),
            seedDepth = value(GrowingField.DEPTH),
            plantSpacing = value(GrowingField.SPACING),
            rowSpacing = value(GrowingField.ROW),
            sun = sun(text),
        )
    }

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

    /** Some fronts print the days to maturity alone: "60 DAYS". */
    private fun headline(front: List<OcrLine>): String? =
        front.firstNotNullOfOrNull { daysLine.find(it.text)?.groupValues?.get(1) }

    /** "Packed for" is the growing season. A sell-by date can fall a year earlier or later. */
    private fun year(text: String): String? {
        val match = packedFor.find(text) ?: packedOn.find(text) ?: sellBy.find(text) ?: return null
        val digits = match.groupValues[1]
        return if (digits.length == 2) "20$digits" else digits
    }

    private fun weight(text: String): String? {
        // "1g" set tight reads as "lg".
        val match = netWeight.find(text.replace(Regex("\\b[lI]g\\b"), "1 g")) ?: return null
        val (amount, unit) = match.destructured
        return "$amount ${if (unit.equals("mg", ignoreCase = true)) "mg" else "g"}"
    }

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
}
