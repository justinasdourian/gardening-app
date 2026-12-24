package com.gardeningapp.data.scan

import kotlin.math.abs
import kotlin.math.max

private const val NUMBER = "(?:\\d+/\\d+|\\d+(?:\\.\\d+)?)"
private const val UNIT = "(?:\"|'|in\\b\\.?|inch(?:es)?\\b|ft\\b\\.?|feet\\b)"

private val days =
    Regex(
        "(?<![\\d/.$])\\d{1,3}(?:-\\d{1,3})?(?![\\d/\"'°%]|(?:-\\d+)? ?(?:F\\b|in\\b|inch|ft\\b|hrs|hours|cm|mm|seed|g\\b))",
    )
private val length = Regex("($NUMBER)\\s*($UNIT)?(?:\\s*[- ]\\s*($NUMBER))?\\s*($UNIT)", RegexOption.IGNORE_CASE)
private val grouped = Regex(
    "(\\d+(?:-\\d+)?) seeds? (every|per) ($NUMBER(?:-$NUMBER)?\\s*$UNIT|mound|hill)",
    RegexOption.IGNORE_CASE,
)

/** How a growing value is printed, and the form it is stored in. */
internal enum class ValueKind {
    DAYS,
    LENGTH,
    SPACING,
    ;

    /** The values of this kind in [text], in stored form, with where each was printed. */
    fun findAll(text: String): List<Pair<String, IntRange>> = when (this) {
        DAYS -> days.findAll(text).map { it.value to it.range }.toList()

        LENGTH -> length.findAll(text).map { lengthForm(it) to it.range }.toList()

        SPACING ->
            grouped.findAll(text).map { groupForm(it) to it.range }.toList().ifEmpty { LENGTH.findAll(text) }
    }

    /** The first value of this kind in [text], in stored form. */
    fun find(text: String): String? = findAll(text).firstOrNull()?.first

    private fun lengthForm(match: MatchResult): String {
        // "8' 12'" and "12\" - 16\"" repeat the unit, so only the last one is kept.
        val (low, firstUnit, high, lastUnit) = match.destructured
        // "8'-12\"" is a misread of feet: nobody spaces rows from feet to inches.
        val isFeet = listOf(firstUnit, lastUnit).any { it == "'" || it.startsWith("f", ignoreCase = true) }
        val range = if (high.isEmpty()) low else "$low-$high"
        return "$range ${if (isFeet) "ft" else "in"}"
    }

    private fun groupForm(match: MatchResult): String {
        val (count, joiner, spot) = match.destructured
        val place = length.find(spot)?.let(::lengthForm) ?: spot.lowercase()
        return if (count == "1" && joiner.equals("every", ignoreCase = true)) place else "$count seeds $joiner $place"
    }
}

/** A growing field: the labels packets print for it and the kind of value that goes with them. */
internal enum class PrintedField(val labels: Regex, val kind: ValueKind) {
    MATURITY(label("days to maturity|maturity|matures(?: in)?|days to harvest|days to hai"), ValueKind.DAYS),
    EMERGE(
        label(
            "days to emerge|days to germinat(?:e|ion)|days to sprout|sprouts in|sprouts|germinat(?:es|ion) in|germinate$",
        ),
        ValueKind.DAYS,
    ),
    DEPTH(label("seed depth|planting depth|depth to seed|depth|plant seeds"), ValueKind.LENGTH),
    ROW(label("row spacing|row space"), ValueKind.LENGTH),
    SPACING(label("seed spacing|plant spacing|plant space|space seeds|spacing"), ValueKind.SPACING),
    ;

    /**
     * Whether [value], in stored form, can be this field. No seed goes deeper than a few inches, so "loosen the
     * soil to a depth of 8 in" is about digging.
     */
    fun accepts(value: String): Boolean = this != DEPTH ||
        (value.endsWith(" in") && value.removeSuffix(" in").split('-').all { inches(it) <= MAX_SEED_DEPTH_IN })

    private fun inches(number: String): Double =
        number.split('/').map(String::toDouble).reduce { top, bottom -> top / bottom }
}

private const val MAX_SEED_DEPTH_IN = 3

private fun label(alternatives: String) = Regex("(?<![a-z])(?:$alternatives)\\s*:?", RegexOption.IGNORE_CASE)

// Lazy: the enum calls label() in this file, so an eager value would read the entries before they exist.
private val anyLabel by lazy {
    Regex(PrintedField.entries.joinToString("|") { it.labels.pattern }, RegexOption.IGNORE_CASE)
}

/**
 * The value printed with [field]'s label: on the label's own line, or failing that the nearest value of the
 * right kind, since many packets set their growing info as a table. Lines are only compared with lines that
 * read the same way, as some packets set that table sideways.
 */
internal fun List<OcrLine>.valueFor(field: PrintedField): String? {
    val found = groupBy { it.quarterTurns }.values.map { group -> Panel(group.map { it.upright() }, field) }
    return found.firstNotNullOfOrNull { it.onLabelLine() } ?: found.firstNotNullOfOrNull { it.nearLabel() }
}

/** The lines of one reading direction, searched for one field. */
private class Panel(private val lines: List<OcrLine>, private val field: PrintedField) {
    private val stacks = lines.stacks()
    private val labels: List<Pair<OcrLine, MatchResult>> = run {
        // A label split over two rows, such as "Row" over "Spacing", wins over either half alone.
        val split = stacks.flatMap { stack ->
            field.labels.findAll(stack.merged.text)
                .filter { it.spans(stack) }
                .map { stack to (stack.merged to it) }
                .toList()
        }
        val halves = stacks
            .filter { stack -> anyLabel.findAll(stack.merged.text).any { it.spans(stack) } }
            .flatMap { listOf(it.upper, it.lower) }
        val whole = lines.filterNot { it in halves }
            .flatMap { line -> field.labels.findAll(line.text).map { line to it }.toList() }
        (split.map { it.second } + whole).filterNot { (line, match) ->
            // "Row Spacing" also contains "Spacing".
            field == PrintedField.SPACING && line.text.substring(0, match.range.first).endsWith("row ", true)
        }
    }

    fun onLabelLine(): String? = labels.firstNotNullOfOrNull { (line, match) -> onSameLine(line, match, field) }

    fun nearLabel(): String? = labels.firstNotNullOfOrNull { (line, match) -> nearest(line.slice(match.range)) }

    private fun nearest(label: OcrLine): String? {
        val wrapped = if (field.kind == ValueKind.SPACING) stacks.map { it.merged } else emptyList()
        val cells = (lines + wrapped)
            .filter { !anyLabel.containsMatchIn(it.text) && it.text.length <= MAX_TABLE_CELL_CHARS }
            // "1 seed every 4\"" is a spacing, never a depth or a row width.
            .filter { field.kind == ValueKind.SPACING || !it.text.contains("seed", ignoreCase = true) }
        val values = cells.flatMap { line ->
            field.kind.findAll(line.text)
                .filter { field.accepts(it.first) }
                .map { (value, range) -> value to line.slice(range) }
        }
        return values
            .map { (value, box) -> value to distance(label, box) }
            .filter { it.second <= label.height * MAX_GAP_IN_LABELS }
            // At much the same distance "3 seeds every 3 in" says more than a bare length.
            .minByOrNull { if ("seed" in it.first) it.second / 2 else it.second }
            ?.first
    }
}

/** Whether a match in a stack's text takes words from both rows, not just the space between them. */
private fun MatchResult.spans(stack: Stack): Boolean =
    range.first < stack.upper.text.length && range.last > stack.upper.text.length

private fun onSameLine(line: OcrLine, label: MatchResult, field: PrintedField): String? {
    val after = line.text.substring(label.range.last + 1)
    val next = anyLabel.find(after)
    // "Seed Depth Plant Space 1/2\"": with two labels and then the values, position decides instead.
    if (next != null && after.substring(0, next.range.first).isBlank()) return null
    val untilNext = next?.let { after.substring(0, it.range.first) } ?: after
    fun find(text: String): String? = field.kind.findAll(text).map { it.first }.firstOrNull(field::accepts)
    find(untilNext.take(MAX_VALUE_CHARS))?.let { return it }
    // "7-14 days Sprouts": the value leads and the label ends the line.
    val before = line.text.substring(0, label.range.first)
    val isTrailingLabel = untilNext.isBlank() && anyLabel.find(before) == null
    return if (isTrailingLabel) find(before.takeLast(MAX_VALUE_CHARS)) else null
}

/** Gap between two boxes, weighted so a value right of or below its label beats one left of or above it. */
private fun distance(label: OcrLine, value: OcrLine): Int {
    val dx = max(0, max(value.left - label.right, label.left - value.right))
    val dy = max(0, max(value.top - label.bottom, label.top - value.bottom))
    val isBackwards = value.bottom <= label.top || value.right <= label.left
    // Sideways offset between centers breaks ties between columns.
    val drift = abs((value.left + value.right) - (label.left + label.right)) / DRIFT_DIVISOR
    return (dx + dy * 2 + drift) * (if (isBackwards) BACKWARDS_WEIGHT else 1)
}

private const val MAX_VALUE_CHARS = 40
private const val MAX_TABLE_CELL_CHARS = 30
private const val MAX_GAP_IN_LABELS = 8
private const val DRIFT_DIVISOR = 8
private const val BACKWARDS_WEIGHT = 4
