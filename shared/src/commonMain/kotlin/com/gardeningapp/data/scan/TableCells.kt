package com.gardeningapp.data.scan

import kotlin.math.min

/** The part of an upright line that [range] of its text covers, assuming evenly spaced characters. */
internal fun OcrLine.slice(range: IntRange): OcrLine {
    val width = right - left
    return copy(
        text = text.substring(range),
        left = left + width * range.first / text.length,
        right = left + width * (range.last + 1) / text.length,
    )
}

/** Two upright lines where [lower] continues [upper] on the next row, as one. */
internal data class Stack(val upper: OcrLine, val lower: OcrLine) {
    val merged = OcrLine(
        "${upper.text} ${lower.text}",
        min(upper.left, lower.left),
        upper.top,
        maxOf(upper.right, lower.right),
        lower.bottom,
    )
}

/** Every pair of lines set one right under the other, such as "Days to" over "Sprout". */
internal fun List<OcrLine>.stacks(): List<Stack> = flatMap { upper ->
    filter { lower ->
        val gap = lower.top - upper.bottom
        lower.top > upper.top && gap > -upper.height / 2 && gap < upper.height &&
            lower.left < upper.right && lower.right > upper.left
    }.map { Stack(upper, it) }
}
