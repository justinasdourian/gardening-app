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

/**
 * What is under [point], in map pixels, or null for empty yard. A bed's name tag is [tagReach] pixels tall
 * above the bed and at least [tagMinWidth] wide, so tags of narrow beds stay tappable; tags win over squares
 * so a tag tap never lands on the bed beside it. Squares use the same geometry as drawing, so a tap lands on
 * the square it was drawn on, whatever the bed's rotation.
 */
fun findTouch(beds: List<Bed>, view: YardView, point: Offset, tagReach: Float, tagMinWidth: Float): YardTouch? {
    beds.asReversed().firstOrNull { isOnTag(it, view, point, tagReach, tagMinWidth) }?.let { return YardTouch.Tag(it) }
    val feet = view.toYard(point)
    val cell = YardCell(floor(feet.x).toInt(), floor(feet.y).toInt())
    return beds.asReversed().firstNotNullOfOrNull { bed ->
        YardGeometry.yardCellToSquare(bed.rowCount, bed.columnCount, bed.placement, cell)
            ?.let { YardTouch.Square(bed, it) }
    }
}

/** True when [point], in map pixels, is anywhere over [bed]'s footprint. */
fun isOverBed(bed: Bed, view: YardView, point: Offset): Boolean {
    val feet = view.toYard(point)
    val footprint = bed.footprint
    return feet.x >= footprint.left && feet.x < footprint.right && feet.y >= footprint.top && feet.y < footprint.bottom
}

private fun isOnTag(bed: Bed, view: YardView, point: Offset, reach: Float, minWidth: Float): Boolean {
    val footprint = bed.footprint
    val left = view.offset.x + footprint.left * view.zoom
    val top = view.offset.y + footprint.top * view.zoom
    val width = maxOf(footprint.width * view.zoom, minWidth)
    return point.y >= top - reach && point.y < top && point.x >= left && point.x <= left + width
}
