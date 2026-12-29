package com.gardeningapp.data.scan

import com.gardeningapp.data.CropNames
import kotlin.math.abs

/** Finds the crop and variety from the biggest known crop name and the text around it. */
internal class CropAndVariety(private val knownCrops: List<String>) {
    private val builtIn: List<Pair<String, String>> =
        PacketNames.commonCrops.map { it to it } + PacketNames.cropAliases.toList()

    /** Each printed name to the crop it counts as. A saved "Tomatoes" counts as "Tomato" until [saved]. */
    private val aliases: List<Pair<Regex, String>> =
        (knownCrops.map { own -> own to (builtIn.firstOrNull { sameCrop(it.first, own) }?.second ?: own) } + builtIn)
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

    fun find(front: List<OcrLine>, back: List<OcrLine>, knownVarieties: Map<String, List<String>>): Result {
        val onFront = biggestMatch(front)
        // The back is mostly description, so only a line set as a title names its crop.
        val bodyHeight = back.map { it.upright().height }.sorted().getOrElse(back.size / 2) { 0 }
        val onBack = biggestMatch(back.filter { isTitle(it, bodyHeight) })
        val match = onFront ?: onBack ?: return inProse(front, back, knownVarieties)
        val compound = compoundCrop(match)
        val crop = compound ?: match.crop
        val guess = onFront?.let { beside(it, compound) ?: nearCrop(it, front) }
            ?: onBack?.takeIf { it.crop == match.crop }?.let { beside(it, compound) ?: nearCrop(it, back) }
        val variety = known(varietiesOf(crop, knownVarieties), guess, front, back) ?: guess
        return result(crop, variety)
    }

    private fun result(crop: String, variety: String?) =
        Result(saved(crop), variety?.let { displayForm(it.replace(strayPeriod, "")) })

    /** The gardener's own name for [crop], so a scan doesn't file "Tomato" beside their "Tomatoes". */
    private fun saved(crop: String): String = knownCrops.firstOrNull { CropNames.key(it) == CropNames.key(crop) }
        ?: knownCrops.firstOrNull { sameCrop(it, crop) }
        ?: crop

    private fun varietiesOf(crop: String, knownVarieties: Map<String, List<String>>): List<String> =
        knownVarieties.filterKeys { sameCrop(it, crop) }.values.flatten()

    /** Whether two names differ only in case, spaces, hyphens or a plural ending. */
    private fun sameCrop(first: String, second: String): Boolean = singular(first) == singular(second)

    private fun singular(name: String): String {
        val letters = CropNames.key(name).filter { it.isLetterOrDigit() }
        return when {
            letters.endsWith("ies") -> letters.dropLast(3) + "y"
            pluralWithEs.containsMatchIn(letters) -> letters.dropLast(2)
            letters.endsWith("ss") -> letters
            else -> letters.removeSuffix("s")
        }
    }

    /**
     * Arched or stylized lettering can leave the crop's name unreadable everywhere but the description. A crop is
     * taken from there only when it is named at least twice and a name on the front starts the way the description
     * calls it, as "Mammoth" does in "Mammoth Sunflower". That keeps a companion plant from being taken.
     */
    private fun inProse(front: List<OcrLine>, back: List<OcrLine>, knownVarieties: Map<String, List<String>>): Result {
        val text = (front + back).joined()
        var rest = text
        val counts = mutableMapOf<String, Int>()
        for ((pattern, crop) in aliases) {
            counts[crop] = (counts[crop] ?: 0) + pattern.findAll(rest).count()
            // Taken out, so the "Pea" in "Snap Pea" isn't counted again.
            rest = rest.replace(pattern, " ")
        }
        val named = counts.filterValues { it >= MIN_PROSE_MENTIONS }
            .mapNotNull { (crop, count) -> nameLine(crop, front, text)?.let { Triple(crop, it, count) } }
        val most = named.maxOfOrNull { it.third }
        val (crop, name) = named.singleOrNull { it.third == most } ?: return Result(null, null)
        val variety = known(varietiesOf(crop, knownVarieties), name, front, back) ?: name
        return result(crop, variety)
    }

    /** The biggest name on the front that starts with a word [text] puts before [crop]. */
    private fun nameLine(crop: String, front: List<OcrLine>, text: String): String? {
        val qualifiers = aliases.filter { it.second == crop }
            .flatMap { it.first.findAll(text).toList() }
            .mapNotNull { text.take(it.range.first).trimEnd().substringAfterLast(' ').takeIf(::isName) }
        return front
            .filter { line -> isName(line.text) && qualifiers.any { line.text.startsWith("$it ", ignoreCase = true) } }
            .maxByOrNull { it.upright().height }
            ?.text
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
        .filter(::isHeading)
        .mapNotNull { line ->
            aliases.firstOrNull { it.first.containsMatchIn(line.text) }?.let { Match(line, it.second, it.first) }
        }
        .maxByOrNull { it.line.upright().height }

    /**
     * The gardener's own variety of this crop, when the packet prints it in whole words. A common word such as
     * "Red" turns up in descriptions, so it only wins over [guess], the name read beside the crop, when it says as
     * much as the guess does or has a front line to itself.
     */
    private fun known(varieties: List<String>, guess: String?, front: List<OcrLine>, back: List<OcrLine>): String? {
        val text = (front + back).joined()
        val printed = varieties
            .sortedByDescending { it.length }
            .map { it to normalizePacketText(it) }
            .filter { (_, name) -> wholeWords(name).containsMatchIn(text) }
        val overGuess = printed.firstOrNull { (_, name) ->
            front.any { it.text.trim(*EDGES).equals(name, ignoreCase = true) } ||
                (guess != null && wholeWords(guess).containsMatchIn(name))
        }
        if (overGuess != null || guess != null) return overGuess?.first
        return printed.firstOrNull { (_, name) ->
            front.any { isHeading(it) && wholeWords(name).containsMatchIn(it.text) }
        }?.first
    }

    /**
     * "Cherokee Purple Tomato" set larger than the description, or "ZINNIA" alone, which can measure short for
     * lack of descenders. Not "plant near tomatoes to" or a labeled list such as "Companions: Tomatoes, Basil".
     */
    private fun isTitle(line: OcrLine, bodyHeight: Int): Boolean = ':' !in line.text &&
        (line.upright().height >= bodyHeight * MIN_TITLE_HEIGHT || isShoutedName(line.text)) &&
        line.text.split(' ').none { it.length >= MIN_TITLE_WORD_LENGTH && it.first().isLowerCase() }

    private fun isShoutedName(text: String): Boolean =
        text.none { it.isLowerCase() } && aliases.any { it.first.matches(text.trim(*EDGES)) }

    private fun wholeWords(name: String) =
        Regex("(?<![\\p{L}\\p{N}])${Regex.escape(name)}(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)

    private fun isHeading(line: OcrLine): Boolean = line.text.split(' ').size <= MAX_HEADING_WORDS

    /** "BEET Detroit Dark Red" and "Renegade SPINACH": the rest of the crop's own line. */
    private fun besideCrop(match: Match): String? = aliases.filter { it.second == match.crop }
        // "MACHE | CORN SALAD" names the crop twice.
        .fold(match.line.text) { text, alias -> text.replace(alias.first, " ") }
        .trim(*EDGES)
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
        const val MIN_TITLE_WORD_LENGTH = 4

        /** How much taller than the back's typical line a title is, beyond the jitter of measured text. */
        const val MIN_TITLE_HEIGHT = 1.2

        /** Punctuation around a name. */
        val EDGES = charArrayOf(' ', ',', '-', '.', ':', '(', ')', '|')

        // "Tomatoes", "Radishes", "Peaches".
        val pluralWithEs = Regex("(?:o|ch|sh|x|ss)es$")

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
