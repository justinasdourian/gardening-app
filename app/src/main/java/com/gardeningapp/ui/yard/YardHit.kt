package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardGeometry
import com.gardeningapp.data.YardRect
import kotlin.math.floor

/** What a touch landed on: a bed's name tag, or one of its squares. */
sealed interface YardTouch {
    val bed: Bed

    data class Tag(override val bed: Bed) : YardTouch

    data class Square(override val bed: Bed, val square: BedSquare) : YardTouch
}

/** The map's current zoom (pixels per foot) and where the yard's origin sits, for turning pixels into feet. */
data class YardView(val zoom: Float, val offset: Offset) {
    fun toYard(point: Offset): Offset = (point - offset) / zoom
}

/** Pixel sizes that touch handling needs from the drawing. */
data class TouchSizes(val tagReach: Float, val minFramePadding: Float)

/**
 * What is under [point], in map pixels, or null for empty yard. A bed's name tag is [TouchSizes.tagReach] pixels
 * tall above the bed's frame and [tagWidths] wide (the widths the tags are drawn at), so tags of narrow beds stay
 * tappable. The tag of [topBedId], the bed being edited, is on top of its neighbors'. Tags
 * win over squares so a tag tap never lands on the bed beside it. Squares use the same geometry as drawing, so a
 * tap lands on the square it was drawn on, whatever the bed's rotation. A tap on the frame counts for the nearest
 * square, unless it is on a neighbor's square.
 */
fun findTouch(
    beds: List<Bed>,
    view: YardView,
    point: Offset,
    sizes: TouchSizes,
    tagWidths: Map<Long, Float>,
    topBedId: Long? = null,
): YardTouch? {
    val tagsTopDown = beds.sortedBy { it.id == topBedId }.asReversed()
    tagsTopDown.firstOrNull { isOnTag(it, view, point, sizes, tagWidths.getValue(it.id)) }
        ?.let { return YardTouch.Tag(it) }
    val frame = framePadding(view.zoom, sizes.minFramePadding)
    val topDown = beds.asReversed()
    return topDown.firstNotNullOfOrNull { squareAt(it, view, point, reach = 0f) }
        ?: topDown.firstNotNullOfOrNull { squareAt(it, view, point, reach = frame) }
}

/** The square of [bed] under [point], counting [reach] pixels around the footprint as its outermost squares. */
private fun squareAt(bed: Bed, view: YardView, point: Offset, reach: Float): YardTouch.Square? {
    if (!isWithin(bed, view, point, reach)) return null
    val footprint = bed.footprint
    val feet = view.toYard(point)
    val cell = YardCell(
        floor(feet.x).toInt().coerceIn(footprint.left, footprint.right - 1),
        floor(feet.y).toInt().coerceIn(footprint.top, footprint.bottom - 1),
    )
    return YardGeometry.yardCellToSquare(bed.rowCount, bed.columnCount, bed.placement, cell)
        ?.let { YardTouch.Square(bed, it) }
}

/** True when [point], in map pixels, is anywhere over [bed], its frame included. */
fun isOverBed(bed: Bed, view: YardView, point: Offset, minFramePadding: Float): Boolean =
    isOverFootprint(bed.footprint, view, point, minFramePadding)

/** True when [point], in map pixels, is over [footprint], its frame included. */
fun isOverFootprint(footprint: YardRect, view: YardView, point: Offset, minFramePadding: Float): Boolean =
    isWithin(footprint, view, point, framePadding(view.zoom, minFramePadding))

private fun isWithin(bed: Bed, view: YardView, point: Offset, reach: Float): Boolean =
    isWithin(bed.footprint, view, point, reach)

private fun isWithin(footprint: YardRect, view: YardView, point: Offset, reach: Float): Boolean {
    val local = point - view.offset
    return local.x >= footprint.left * view.zoom - reach &&
        local.x < footprint.right * view.zoom + reach &&
        local.y >= footprint.top * view.zoom - reach &&
        local.y < footprint.bottom * view.zoom + reach
}

private fun isOnTag(bed: Bed, view: YardView, point: Offset, sizes: TouchSizes, width: Float): Boolean {
    val footprint = bed.footprint
    val left = view.offset.x + footprint.left * view.zoom
    val bottom = view.offset.y + footprint.top * view.zoom - framePadding(view.zoom, sizes.minFramePadding)
    return point.y >= bottom - sizes.tagReach && point.y < bottom && point.x >= left && point.x <= left + width
}
