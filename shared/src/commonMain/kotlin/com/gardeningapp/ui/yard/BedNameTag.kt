package com.gardeningapp.ui.yard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Bed
import com.gardeningapp.ui.components.drawCalyx

private val TagGap = 2.dp
private val TagStartPadding = 2.dp
private val TagEndPadding = 6.dp
private val TagMaxWidth = 120.dp
private val TagNeighborGap = 4.dp
private val TagCornerRadius = 8.dp
private val CalyxSize = 14.dp
private val CalyxGap = 5.dp
private const val ELLIPSIS = "..."
private const val MIN_LETTERS = 2
private const val TAG_CACHE_SIZE = 64

/**
 * How far a bed's name tag reaches above the bed, in pixels, when its name is set on lines [lineHeight] tall.
 * Touches in this strip belong to the tag, and it grows with the user's font size.
 */
internal fun Density.tagReach(lineHeight: TextUnit): Float = lineHeight.toPx() + TagGap.toPx()

/** Pixel sizes that decide how wide each bed's name tag may be. */
internal data class TagSizes(val reach: Float, val chrome: Float, val maxWidth: Float, val neighborGap: Float)

internal fun Density.tagSizes(lineHeight: TextUnit) = TagSizes(
    reach = tagReach(lineHeight),
    chrome = TagStartPadding.toPx() + CalyxSize.toPx() + CalyxGap.toPx() + TagEndPadding.toPx(),
    maxWidth = TagMaxWidth.toPx(),
    neighborGap = TagNeighborGap.toPx(),
)

/** Each bed's tag width in pixels, by bed id, for the beds at this zoom. See [tagWidths]. */
internal typealias TagWidthsOf = (beds: List<Bed>, zoom: Float, selectedBedId: Long?) -> Map<Long, Float>

/** A function that lays out every tag, measuring names in the user's font size. */
@Composable
internal fun rememberTagWidths(): TagWidthsOf {
    val density = LocalDensity.current
    val style = bedNameStyle()
    val textMeasurer = rememberTextMeasurer(cacheSize = TAG_CACHE_SIZE)
    return remember(density, style, textMeasurer) {
        val sizes = density.tagSizes(style.lineHeight)
        val widthsOf: TagWidthsOf = { beds, zoom, selectedBedId ->
            tagWidths(beds, zoom, selectedBedId, sizes) { textMeasurer.measure(it.name, style).size.width.toFloat() }
        }
        widthsOf
    }
}

/**
 * Draws the calyx and [name] just above a bed whose top-left is the draw origin, on a tag that may be [tagWidth]
 * pixels wide. A name that doesn't fit ends in a literal "..." (three dots), not Compose's single-character
 * ellipsis, per the design. If not even two letters fit, the calyx is drawn alone.
 */
internal fun DrawScope.drawBedNameTag(
    name: String,
    tagWidth: Float,
    textMeasurer: TextMeasurer,
    style: TextStyle,
    background: Color,
    calyxColor: Color,
) {
    val calyx = CalyxSize.toPx()
    val textLeft = TagStartPadding.toPx() + calyx + CalyxGap.toPx()
    val chrome = textLeft + TagEndPadding.toPx()
    val text = fitName(name, tagWidth - chrome) { textMeasurer.measure(it, style).size.width.toFloat() }
    val layout = textMeasurer.measure(text, style)
    val tagHeight = maxOf(style.lineHeight.toPx(), layout.size.height.toFloat())
    val top = -(tagHeight + TagGap.toPx())
    val drawnWidth = if (text.isEmpty()) calyx + 2 * TagStartPadding.toPx() else layout.size.width + chrome
    drawRoundRect(
        color = background,
        topLeft = Offset(0f, top),
        size = Size(drawnWidth, tagHeight),
        cornerRadius = CornerRadius(TagCornerRadius.toPx()),
    )
    drawCalyx(Offset(TagStartPadding.toPx(), top + (tagHeight - calyx) / 2), calyx, calyxColor)
    if (text.isNotEmpty()) drawText(layout, topLeft = Offset(textLeft, top + (tagHeight - layout.size.height) / 2))
}

/**
 * [name] if [measure] says it fits in [maxWidth], else its longest prefix that fits when followed by "...", or ""
 * when that prefix would have fewer than two letters. [measure] gives a string's width in the same unit as
 * [maxWidth].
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
    return if (name.take(fits).trimEnd().length < MIN_LETTERS) "" else candidate(fits)
}
