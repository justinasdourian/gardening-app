package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.YardGeometry
import com.gardeningapp.data.YardRect
import com.gardeningapp.ui.components.CropArt
import com.gardeningapp.ui.components.drawCalyx
import com.gardeningapp.ui.components.drawCrop
import com.gardeningapp.ui.components.drawSeal
import com.gardeningapp.ui.theme.GardenColors

internal val MinFramePadding = 2.dp
private val MinFrameCorner = 3.dp
private val MinSquareGap = 1.dp
private val MinSquareCorner = 1.dp
private val MaxLipHeight = 3.dp
private val SelectedOutlineWidth = 3.dp
private val OutlineGap = 3.dp

/** The side of a square on screen from which it shows its crop's full icon. A tap on a smaller bed zooms in. */
internal val CropIconMinSquare = 28.dp

/** Down to this side a square shows the icon without inner lines; below it, only the crop's color. */
private val CropShapeMinSquare = 20.dp

private val PlannedMarkWidth = 1.5.dp
private val PlannedMarkDash = 3.dp
private val PlannedMarkGap = 2.dp

private const val FRAME_PADDING_PER_FOOT = 0.11f
private const val FRAME_CORNER_PER_FOOT = 0.14f
private const val SQUARE_GAP_PER_FOOT = 0.055f
private const val SQUARE_CORNER_PER_FOOT = 0.08f
private const val ICON_PER_SQUARE = 0.76f
private const val LIP_PER_FOOT = 0.07f
private const val SEAM_PER_GAP = 0.6f

/** The share of the plant animation spent on the calyx popping up, before the crop fills in. */
private const val CALYX_PART = 0.4f
private const val CALYX_PER_SQUARE = 0.6f

/**
 * The wood frame's width on each side of a bed drawn at [zoom] pixels per foot, at least [minPadding]. The frame
 * sits outside the footprint, so every square is a full foot. Touch handling uses it too.
 */
internal fun framePadding(zoom: Float, minPadding: Float): Float = maxOf(minPadding, zoom * FRAME_PADDING_PER_FOOT)

/** The one-foot cell [square] covers at [zoom] pixels per foot, in pixels from [bed]'s footprint's top-left. */
internal fun squareBounds(bed: Bed, square: BedSquare, zoom: Float): Rect {
    val footprint = bed.footprint
    val cell = YardGeometry.squareToYardCell(bed.rowCount, bed.columnCount, bed.placement, square.row, square.column)
    val topLeft = Offset((cell.x - footprint.left) * zoom, (cell.y - footprint.top) * zoom)
    return Rect(topLeft, Size(zoom, zoom))
}

/** Where the middle of [square] is drawn, in pixels from the yard's origin. */
internal fun squareCenter(bed: Bed, square: BedSquare, zoom: Float): Offset =
    Offset(bed.footprint.left * zoom, bed.footprint.top * zoom) + squareBounds(bed, square, zoom).center

/**
 * Draws a bed's wood frame, with its lip below, around a footprint of [footprintSize] pixels at [topLeft]. Frames
 * go under every bed's squares, so beds that touch never cover each other's.
 */
internal fun DrawScope.drawBedFrame(
    topLeft: Offset,
    footprintSize: Size,
    zoom: Float,
    colors: GardenColors,
    alpha: Float = 1f,
) {
    val frame = framePadding(zoom, MinFramePadding.toPx())
    val frameTopLeft = topLeft - Offset(frame, frame)
    val frameSize = Size(footprintSize.width + 2 * frame, footprintSize.height + 2 * frame)
    val corner = CornerRadius(maxOf(MinFrameCorner.toPx(), zoom * FRAME_CORNER_PER_FOOT))
    val lip = minOf(MaxLipHeight.toPx(), zoom * LIP_PER_FOOT)
    drawRoundRect(colors.bedLip, frameTopLeft + Offset(0f, lip), frameSize, corner, alpha = alpha)
    drawRoundRect(colors.bedFrame, frameTopLeft, frameSize, corner, alpha = alpha)
}

/**
 * A line of yard showing between beds that touch, so they don't read as one. It is narrower than the wood between
 * squares, so it covers none of them.
 */
internal fun DrawScope.drawBedSeams(footprints: List<YardRect>, view: YardView, color: Color) {
    val frame = framePadding(view.zoom, MinFramePadding.toPx())
    val width = maxOf(MinSquareGap.toPx(), view.zoom * SQUARE_GAP_PER_FOOT) * SEAM_PER_GAP
    footprints.forEachIndexed { index, footprint ->
        for (other in footprints.drop(index + 1)) {
            val seam = seamBetween(footprint, other) ?: continue
            // Out to the edge of the frame at both ends.
            val reach = if (seam.start.x == seam.end.x) Offset(0f, frame) else Offset(frame, 0f)
            val start = view.offset + seam.start * view.zoom - reach
            val end = view.offset + seam.end * view.zoom + reach
            drawLine(color, start, end, width)
        }
    }
}

/** What [drawBed] needs besides the bed itself. */
internal class BedPaint(
    val colors: GardenColors,
    /** The square of a planted crop that has no drawing, and so no wash of its own. */
    val sealWash: Color,
    val plannedMark: Color,
    /** Outlines the squares to clear before a bed can be removed. */
    val cropOutline: Color,
    val textMeasurer: TextMeasurer,
    val sealStyle: TextStyle,
)

/** What a planted square shows, worked out when the plantings change instead of on every frame. */
internal class SquareCrop(val art: CropArt?, val letter: String, val isPlanned: Boolean)

/** A crop part way into its square. [progress] runs from 0 to 1; with [isReduced] motion it only fades in. */
internal class Arrival(val square: BedSquare, val progress: Float, val isReduced: Boolean)

/**
 * Draws a bed's squares filling this scope, which is its footprint: wood between them and one tile per square. The
 * frame around them is [drawBedFrame]. Squares are drawn at their yard cells through [YardGeometry], so a turned bed
 * needs no canvas rotation and crop icons stay upright.
 */
internal fun DrawScope.drawBed(
    bed: Bed,
    crops: Map<BedSquare, SquareCrop>,
    selected: BedSquare?,
    paint: BedPaint,
    outlineCrops: Boolean = false,
    arrival: Arrival? = null,
) {
    val zoom = size.width / bed.footprint.width
    val gap = maxOf(MinSquareGap.toPx(), zoom * SQUARE_GAP_PER_FOOT)
    drawRect(paint.colors.bedFrame)
    for (row in 0 until bed.rowCount) {
        for (column in 0 until bed.columnCount) {
            val square = BedSquare(row, column)
            val bounds = squareBounds(bed, square, zoom).deflate(gap / 2)
            val topLeft = bounds.topLeft
            val squareSize = bounds.size
            val arriving = arrival?.takeIf { it.square == square && it.progress < 1f }
            if (arriving == null) {
                drawSquare(topLeft, squareSize, zoom, crops[square], paint)
            } else {
                drawArrival(topLeft, squareSize, zoom, crops[square], arriving, paint)
            }
            if (square == selected) drawSquareOutline(topLeft, squareSize, paint.colors.selectedSquare)
            if (outlineCrops && square in crops) drawSquareOutline(topLeft, squareSize, paint.cropOutline)
        }
    }
}

private fun DrawScope.drawSquare(topLeft: Offset, size: Size, zoom: Float, crop: SquareCrop?, paint: BedPaint) {
    val corner = CornerRadius(maxOf(MinSquareCorner.toPx(), zoom * SQUARE_CORNER_PER_FOOT))
    val background = when {
        crop == null || crop.isPlanned -> paint.colors.soil
        else -> crop.art?.wash ?: paint.sealWash
    }
    drawRoundRect(background, topLeft, size, corner)
    if (crop == null) return
    when {
        size.minDimension >= CropShapeMinSquare.toPx() -> drawSquareIcon(crop, topLeft, size, paint)
        crop.isPlanned -> drawPlannedMark(topLeft, size, corner, paint.plannedMark)
    }
}

/** The calyx pops onto the square, then the crop fills in from the soil up. */
private fun DrawScope.drawArrival(
    topLeft: Offset,
    size: Size,
    zoom: Float,
    crop: SquareCrop?,
    arrival: Arrival,
    paint: BedPaint,
) {
    drawSquare(topLeft, size, zoom, crop = null, paint)
    if (arrival.isReduced) {
        drawSquare(topLeft, size, zoom, crop, paint)
        val corner = CornerRadius(maxOf(MinSquareCorner.toPx(), zoom * SQUARE_CORNER_PER_FOOT))
        drawRoundRect(paint.colors.soil, topLeft, size, corner, alpha = 1f - arrival.progress)
        return
    }
    val filled = ((arrival.progress - CALYX_PART) / (1 - CALYX_PART)).coerceAtLeast(0f)
    clipRect(topLeft.x, topLeft.y + size.height * (1 - filled), topLeft.x + size.width, topLeft.y + size.height) {
        drawSquare(topLeft, size, zoom, crop, paint)
    }
    val side = size.minDimension * CALYX_PER_SQUARE * (arrival.progress / CALYX_PART).coerceAtMost(1f)
    val corner = topLeft + Offset((size.width - side) / 2, (size.height - side) / 2)
    drawCalyx(corner, side, paint.colors.calyx.copy(alpha = 1f - filled))
}

private fun DrawScope.drawSquareIcon(crop: SquareCrop, topLeft: Offset, size: Size, paint: BedPaint) {
    val iconSize = size.minDimension * ICON_PER_SQUARE
    val iconTopLeft = topLeft + Offset((size.width - iconSize) / 2, (size.height - iconSize) / 2)
    val showDetail = size.minDimension >= CropIconMinSquare.toPx()
    if (crop.art != null) {
        drawCrop(crop.art, iconTopLeft, iconSize, crop.isPlanned, showDetail)
    } else {
        drawSeal(crop.letter, iconTopLeft, iconSize, crop.isPlanned, showDetail, paint.textMeasurer, paint.sealStyle)
    }
}

/** All that marks a planned square once it is too small for a sketch of its crop. */
private fun DrawScope.drawPlannedMark(topLeft: Offset, size: Size, corner: CornerRadius, color: Color) {
    val width = PlannedMarkWidth.toPx()
    val dashes = floatArrayOf(PlannedMarkDash.toPx(), PlannedMarkGap.toPx())
    drawRoundRect(
        color = color,
        topLeft = topLeft + Offset(width, width),
        size = Size(size.width - 2 * width, size.height - 2 * width),
        cornerRadius = corner,
        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(dashes)),
    )
}

private fun DrawScope.drawSquareOutline(topLeft: Offset, size: Size, color: Color) {
    val width = SelectedOutlineWidth.toPx()
    drawRoundRect(
        color = color,
        topLeft = topLeft + Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        cornerRadius = CornerRadius(width),
        style = Stroke(width),
    )
}

/** Outlines the whole bed, just outside its frame, to mark it as the one being edited. */
internal fun DrawScope.drawBedOutline(color: Color, frame: Float) {
    val width = SelectedOutlineWidth.toPx()
    val gap = OutlineGap.toPx()
    val inset = -(frame + gap + width / 2)
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(width * 2),
        style = Stroke(width),
    )
}
