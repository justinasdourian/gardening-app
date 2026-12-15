package com.gardeningapp.data.scan

import kotlin.math.abs

/** Finds the crop and variety from the biggest known crop name and the text around it. */
internal class CropAndVariety(knownCrops: List<String>) {
    private val aliases: List<Pair<Regex, String>> =
        ((knownCrops + PacketNames.commonCrops).map { it to it } + PacketNames.cropAliases.toList())
            // Longest first, so "Snap Pea" wins over "Pea". The gardener's own spelling stays first among equals.
            .sortedByDescending { it.first.length }
            .map { (printed, crop) -> pattern(normalizePacketText(printed)) to crop }

    /** Recognition can return a stacked "SNAP / PEA" as "Pea Snap", so two-word names match either way. */
    private fun pattern(name: String): Regex {
        val words = name.split(' ')
        val orders = if (words.size == 2) listOf(words, words.reversed()) else listOf(words)
        val either = orders.joinToString("|") { order -> order.joinToString(" ") { Regex.escape(it) } }
        return Regex("(?<![a-z])(?:$either)(?:e?s)?(?![a-z])", RegexOption.IGNORE_CASE)
    }

    data class Result(val crop: String?, val variety: String?)

    private data class Match(val line: OcrLine, val crop: String, val pattern: Regex)

    fun find(front: List<OcrLine>, back: List<OcrLine>, knownVarieties: List<String>): Result {
        val onFront = biggestMatch(front)
        val onBack = biggestMatch(back)
        val match = onFront ?: onBack ?: return inProse(front, back, knownVarieties)
        val compound = compoundCrop(match)
        val variety = known(front + back, knownVarieties)
            ?: onFront?.let { beside(it, compound) ?: nearCrop(it, front) }
            ?: onBack?.takeIf { it.crop == match.crop }?.let { beside(it, compound) ?: nearCrop(it, back) }
        return result(compound ?: match.crop, variety)
    }

    private fun result(crop: String, variety: String?) =
        Result(crop, variety?.let { displayForm(it.replace(strayPeriod, "")) })

    /**
     * Arched or stylized lettering can leave the crop's name unreadable everywhere but the description. The crop
     * it names most often, and at least twice, is taken. Its variety is the name on the front that starts the way
     * the description calls it, as "Mammoth" does in "Mammoth Sunflower".
     */
    private fun inProse(front: List<OcrLine>, back: List<OcrLine>, knownVarieties: List<String>): Result {
        val text = (front + back).joined()
        var rest = text
        val counts = mutableMapOf<String, Int>()
        for ((pattern, crop) in aliases) {
            counts.merge(crop, pattern.findAll(rest).count(), Int::plus)
            // Taken out, so the "Pea" in "Snap Pea" isn't counted again.
            rest = rest.replace(pattern, " ")
        }
        val most = counts.values.maxOrNull() ?: 0
        val crop = counts.filterValues { it == most }.keys.singleOrNull()
        if (crop == null || most < MIN_PROSE_MENTIONS) return Result(null, null)
        val qualifiers = aliases.filter { it.second == crop }
            .flatMap { it.first.findAll(text).toList() }
            .mapNotNull { text.take(it.range.first).trimEnd().substringAfterLast(' ').takeIf(::isName) }
        val variety = known(front + back, knownVarieties) ?: front
            .filter { line -> isName(line.text) && qualifiers.any { line.text.startsWith("$it ", ignoreCase = true) } }
            .maxByOrNull { it.upright().height }
            ?.text
        return result(crop, variety)
    }

    /** "BEAN BUSHI" is "Bush Bean" with a misread word, not a variety called "Bushi". */
    private fun compoundCrop(match: Match): String? {
        val rest = besideCrop(match)?.lowercase() ?: return null
        return PacketNames.commonCrops.firstOrNull { name ->
            val modifier = name.substringBefore(' ').lowercase()
            name.endsWith(" ${match.crop}") && rest.startsWith(modifier) && rest.length <= modifier.length + 1
        }
    }

    /**
     * The rest of the crop's line, unless it is another name for the crop: in "Arugula | Rocket" the variety is
     * on the line below.
     */
    private fun beside(match: Match, compound: String?): String? =
        if (compound != null || alsoNamed.containsMatchIn(match.line.text)) null else besideCrop(match)

    private fun biggestMatch(lines: List<OcrLine>): Match? = lines
        // Headings are short. A crop named mid-sentence in the description shouldn't win.
        .filter { it.text.split(' ').size <= MAX_HEADING_WORDS }
        .mapNotNull { line ->
            aliases.firstOrNull { it.first.containsMatchIn(line.text) }?.let { Match(line, it.second, it.first) }
        }
        .maxByOrNull { it.line.upright().height }

    private fun known(lines: List<OcrLine>, varieties: List<String>): String? = varieties
        .sortedByDescending { it.length }
        .firstOrNull { variety -> lines.joined().contains(normalizePacketText(variety), ignoreCase = true) }

    /** "BEET Detroit Dark Red" and "Renegade SPINACH": the rest of the crop's own line. */
    private fun besideCrop(match: Match): String? = aliases.filter { it.second == match.crop }
        // "MACHE | CORN SALAD" names the crop twice.
        .fold(match.line.text) { text, alias -> text.replace(alias.first, " ") }
        .trim(' ', ',', '-', '.', ':', '(', ')', '|')
        .takeIf(::isName)

    /** "Golden" set under "Beet": the closest name-like line in the same column. */
    private fun nearCrop(match: Match, lines: List<OcrLine>): String? {
        val crop = match.line.upright()
        return lines
            .filter { it != match.line && it.quarterTurns == match.line.quarterTurns && isName(it.text) }
            .map { it.upright() }
            .filter { it.left < crop.right && it.right > crop.left }
            .map { it to if (it.top >= crop.top) it.top - crop.bottom else (crop.top - it.bottom) * 2 }
            .filter { abs(it.second) <= crop.height * MAX_GAP_IN_HEADINGS }
            .minByOrNull { it.second }
            ?.first?.text
    }

    private fun isName(text: String): Boolean {
        val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return words.size in 1..MAX_VARIETY_WORDS &&
            text.first().isUpperCase() &&
            text.none { it.isDigit() || it in "$,!?\"" } &&
            words.none { it.lowercase().trim('.') in notNames } &&
            PacketNames.seedHouses.keys.none { text.contains(it, ignoreCase = true) }
    }

    private fun displayForm(name: String): String = name.split(' ').joinToString(" ") { word ->
        val isShouting = word.length > 2 && word.none { it.isLowerCase() }
        if (isShouting) word.split('-').joinToString("-") { it.lowercase().replaceFirstChar(Char::uppercase) } else word
    }

    private companion object {
        const val MAX_HEADING_WORDS = 6
        const val MAX_VARIETY_WORDS = 4
        const val MAX_GAP_IN_HEADINGS = 2
        const val MIN_PROSE_MENTIONS = 2

        // The bar between a crop's two names, which can be read as a capital I or a small L.
        val alsoNamed = Regex("\\|| [Il] ")

        // "Mammoth. Russian": a speck read as a period. Short words keep theirs, as in "St. Valery".
        val strayPeriod = Regex("(?<=\\p{L}{4})\\.(?= )")

        val notNames = setOf(
            "seed", "seeds", "organic", "organics", "certified", "usda", "non-gmo", "non", "gmo", "untreated",
            "vegetable", "vegetables", "herb", "herbs", "flower", "flowers", "heirloom", "net", "wt", "the",
            "packet", "packed", "lot", "planting", "instructions", "days", "since", "annual", "perennial",
            "bulb", "seedling", "intermediate", "open", "pollinated",
            "gardening", "garden", "company", "good", "plant", "grow", "new",
        )
    }
}
