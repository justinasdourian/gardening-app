package com.gardeningapp.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.ui.theme.CropPalette
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

private val FullDensityCell = 6.dp
private val DotRadius = 1.4.dp
private const val DOT_ALPHA = 0.3f

/** Below this share the dots are too sparse to see, and a zoomed-out yard skips them. */
private const val MIN_SHARE = 0.005f

/** The ground of [bed] a sown planting covers, [area] in the bed's coordinates before turning. */
class SownGround(val bed: Bed, val area: BedArea)

/**
 * Draws the seed dots of [ground], whose area as drawn fills [rect]. Only cells inside [visible] are visited, so a
 * zoomed-in bed costs what is on screen. [isClear] says whether a spot, in pixels, is free of the icon and label.
 */
internal fun DrawScope.drawSeedDots(ground: SownGround, rect: Rect, visible: Rect, isClear: (Offset) -> Boolean) {
    val view = BedAreas.toView(ground.area, ground.bed)
    val perUnit = rect.width / view.width
    val cellPx = perUnit * SeedDots.CELL_UNITS
    val share = SeedDots.share(cellPx, FullDensityCell.toPx())
    val shown = rect.intersect(visible)
    if (share < MIN_SHARE || shown.width <= 0f || shown.height <= 0f) return
    // The bed's top-left corner as drawn, in pixels.
    val corner = rect.topLeft - Offset(view.left * perUnit, view.top * perUnit)
    val left = floor((shown.left - corner.x) / perUnit).toInt()
    val top = floor((shown.top - corner.y) / perUnit).toInt()
    val right = ceil((shown.right - corner.x) / perUnit).toInt()
    val bottom = ceil((shown.bottom - corner.y) / perUnit).toInt()
    val onScreen = BedAreas.toBed(BedArea(left, top, max(1, right - left), max(1, bottom - top)), ground.bed)
    val area = ground.area
    val cells = SeedDots.CELL_UNITS
    val dots = mutableListOf<Offset>()
    for (cellY in max(area.top, onScreen.top) / cells..(min(area.bottom, onScreen.bottom) - 1) / cells) {
        for (cellX in max(area.left, onScreen.left) / cells..(min(area.right, onScreen.right) - 1) / cells) {
            if (!SeedDots.isKept(ground.bed.id, cellX, cellY, share)) continue
            val at = SeedDots.position(ground.bed.id, cellX, cellY)
            if (at.x < area.left || at.x >= area.right || at.y < area.top || at.y >= area.bottom) continue
            val pixel = corner + toView(at, ground.bed) * perUnit
            if (isClear(pixel)) dots += pixel
        }
    }
    drawPoints(
        points = dots,
        pointMode = PointMode.Points,
        color = CropPalette.Line.copy(alpha = DOT_ALPHA),
        strokeWidth = 2 * max(1f, min(DotRadius.toPx(), cellPx / 4)),
        cap = StrokeCap.Round,
    )
}

/** A point of [bed], in units before turning, where it is drawn: [BedAreas.toView] for a point between units. */
private fun toView(point: Offset, bed: Bed): Offset {
    val width = (bed.columnCount * BedArea.UNITS_PER_FOOT).toFloat()
    val height = (bed.rowCount * BedArea.UNITS_PER_FOOT).toFloat()
    return when (bed.placement.quarterTurns) {
        0 -> point
        1 -> Offset(height - point.y, point.x)
        2 -> Offset(width - point.x, height - point.y)
        3 -> Offset(point.y, width - point.x)
        else -> error("quarterTurns must be 0 to 3, was ${bed.placement.quarterTurns}")
    }
}
