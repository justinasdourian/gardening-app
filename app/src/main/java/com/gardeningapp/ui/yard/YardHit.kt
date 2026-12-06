package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardGeometry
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
data class TouchSizes(val tagReach: Float, val tagMinWidth: Float, val minFramePadding: Float)

/**
 * What is under [point], in map pixels, or null for empty yard. A bed's name tag is [tagReach] pixels tall
 * above the bed and at least [tagMinWidth] wide, so tags of narrow beds stay tappable; tags win over squares
 * so a tag tap never lands on the bed beside it. Squares use the same geometry as drawing, frame included, so a
 * tap lands on the square it was drawn on, whatever the bed's rotation. A tap on the frame counts for the
 * nearest square.
 */
fun findTouch(beds: List<Bed>, view: YardView, point: Offset, sizes: TouchSizes): YardTouch? {
    beds.asReversed().firstOrNull { isOnTag(it, view, point, sizes) }?.let { return YardTouch.Tag(it) }
    return beds.asReversed().firstNotNullOfOrNull { bed -> squareAt(bed, view, point, sizes) }
}

private fun squareAt(bed: Bed, view: YardView, point: Offset, sizes: TouchSizes): YardTouch.Square? {
    val footprint = bed.footprint
    val local = point - Offset(view.offset.x + footprint.left * view.zoom, view.offset.y + footprint.top * view.zoom)
    val frame = framePadding(footprint.width * view.zoom, sizes.minFramePadding)
    val cellWidth = (footprint.width * view.zoom - 2 * frame) / footprint.width
    val cellHeight = (footprint.height * view.zoom - 2 * frame) / footprint.height
    // The drawing's frame is not a whole number of feet, so the cell grid starts [frame] pixels in.
    val bedPixels = Offset(footprint.width * view.zoom, footprint.height * view.zoom)
    if (local.x < 0f || local.y < 0f || local.x >= bedPixels.x || local.y >= bedPixels.y) return null
    val cell = YardCell(
        footprint.left + floor((local.x - frame) / cellWidth).toInt().coerceIn(0, footprint.width - 1),
        footprint.top + floor((local.y - frame) / cellHeight).toInt().coerceIn(0, footprint.height - 1),
    )
    return YardGeometry.yardCellToSquare(bed.rowCount, bed.columnCount, bed.placement, cell)
        ?.let { YardTouch.Square(bed, it) }
}

/** True when [point], in map pixels, is anywhere over [bed]'s footprint. */
fun isOverBed(bed: Bed, view: YardView, point: Offset): Boolean {
    val feet = view.toYard(point)
    val footprint = bed.footprint
    return feet.x >= footprint.left && feet.x < footprint.right && feet.y >= footprint.top && feet.y < footprint.bottom
}

private fun isOnTag(bed: Bed, view: YardView, point: Offset, sizes: TouchSizes): Boolean {
    val footprint = bed.footprint
    val left = view.offset.x + footprint.left * view.zoom
    val top = view.offset.y + footprint.top * view.zoom
    val width = maxOf(footprint.width * view.zoom, sizes.tagMinWidth)
    return point.y >= top - sizes.tagReach && point.y < top && point.x >= left && point.x <= left + width
}
