package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPoint
import kotlin.math.floor
import kotlin.math.roundToInt

/** Pixels per bed unit at the current zoom. */
internal val YardViewport.perUnit: Float get() = zoom / BedArea.UNITS_PER_FOOT

/** Where [bed]'s footprint starts on screen. */
internal fun YardViewport.cornerOf(bed: Bed): Offset =
    offset + Offset(bed.footprint.left * zoom, bed.footprint.top * zoom)

/** Where [area], in [bed]'s coordinates before turning, sits on screen. */
internal fun YardViewport.pixelsOf(bed: Bed, area: BedArea): Rect {
    val view = BedAreas.toView(area, bed)
    val corner = cornerOf(bed)
    return Rect(
        corner.x + view.left * perUnit,
        corner.y + view.top * perUnit,
        corner.x + view.right * perUnit,
        corner.y + view.bottom * perUnit,
    )
}

/** The rectangle [area] of [bed] covers, in feet of yard. */
internal fun feetOf(bed: Bed, area: BedArea): Rect {
    val view = BedAreas.toView(area, bed)
    val foot = BedArea.UNITS_PER_FOOT.toFloat()
    return Rect(
        bed.footprint.left + view.left / foot,
        bed.footprint.top + view.top / foot,
        bed.footprint.left + view.right / foot,
        bed.footprint.top + view.bottom / foot,
    )
}

/** The unit under [pixel] on [bed] as drawn (turned like the map), even off the bed. */
internal fun YardViewport.viewPointAt(bed: Bed, pixel: Offset): BedPoint {
    val unit = (pixel - cornerOf(bed)) / perUnit
    return BedPoint(floor(unit.x).toInt(), floor(unit.y).toInt())
}

/** The point of [bed], in its coordinates before turning, under [pixel]. It may lie off the bed. */
internal fun YardViewport.bedPointAt(bed: Bed, pixel: Offset): BedPoint {
    val view = viewPointAt(bed, pixel)
    return BedAreas.toBed(BedArea(view.x, view.y, 1, 1), bed).let { BedPoint(it.left, it.top) }
}

/** [pixels] in bed units at the current zoom. */
internal fun YardViewport.unitsOf(pixels: Float): Int = (pixels / perUnit).roundToInt()
