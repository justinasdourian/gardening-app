package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.components.drawCalyx

private val TagGap = 2.dp
private val TagStartPadding = 2.dp
private val TagEndPadding = 6.dp
private val TagMinWidth = 60.dp
private val TagCornerRadius = 8.dp
private val CalyxSize = 14.dp
private val CalyxGap = 5.dp
private const val ELLIPSIS = "..."

/**
 * How far a bed's name tag reaches above the bed, in pixels, when its name is set on lines [lineHeight] tall.
 * Touches in this strip belong to the tag, and it grows with the user's font size.
 */
internal fun Density.tagReach(lineHeight: TextUnit): Float = lineHeight.toPx() + TagGap.toPx()

/**
 * Draws the calyx and [name] just above a bed [bedWidth] pixels wide, whose top-left is the draw origin. Long
 * names end in a literal "..." (three dots), not Compose's single-character ellipsis, per the design.
 */
internal fun DrawScope.drawBedNameTag(
    name: String,
    bedWidth: Float,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    background: Color,
    calyxColor: Color,
) {
    val calyx = CalyxSize.toPx()
    val textLeft = TagStartPadding.toPx() + calyx + CalyxGap.toPx()
    val chrome = textLeft + TagEndPadding.toPx()
    val maxTextWidth = maxOf(bedWidth, TagMinWidth.toPx()) - chrome
    val text = fitName(name, maxTextWidth) { textMeasurer.measure(it, style).size.width.toFloat() }
    val layout = textMeasurer.measure(text, style)
    val tagHeight = maxOf(style.lineHeight.toPx(), layout.size.height.toFloat())
    val top = -(tagHeight + TagGap.toPx())
    drawRoundRect(
        color = background,
        topLeft = Offset(0f, top),
        size = Size(layout.size.width + chrome, tagHeight),
        cornerRadius = CornerRadius(TagCornerRadius.toPx()),
    )
    drawCalyx(Offset(TagStartPadding.toPx(), top + (tagHeight - calyx) / 2), calyx, calyxColor)
    drawText(layout, topLeft = Offset(textLeft, top + (tagHeight - layout.size.height) / 2))
}

/**
 * [name] if [measure] says it fits in [maxWidth], else its longest prefix that fits when followed by "...".
 * [measure] gives a string's width in the same unit as [maxWidth].
 */
internal fun fitName(name: String, maxWidth: Float, measure: (String) -> Float): String {
    if (measure(name) <= maxWidth) return name
    fun candidate(prefixLength: Int) = name.take(prefixLength).trimEnd() + ELLIPSIS
    var fits = 0
    var tooLong = name.length
    // Prefixes get wider as they grow, so binary search finds the longest one that fits.
    while (fits + 1 < tooLong) {
        val middle = (fits + tooLong) / 2
        if (measure(candidate(middle)) <= maxWidth) fits = middle else tooLong = middle
    }
    return candidate(fits)
}
