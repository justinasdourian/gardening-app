package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.YardRect
import com.gardeningapp.ui.components.PlantingLook
import com.gardeningapp.ui.components.PlantingPaint
import com.gardeningapp.ui.components.drawPlanting
import com.gardeningapp.ui.theme.GardenColors

internal val MinFramePadding = 2.dp
private val MinFrameCorner = 3.dp
private val MinSeamGap = 1.dp
private val MaxLipHeight = 3.dp
internal val SelectedOutlineWidth = 3.dp
private val OutlineGap = 3.dp

private const val FRAME_PADDING_PER_FOOT = 0.11f
private const val FRAME_CORNER_PER_FOOT = 0.14f
private const val SEAM_GAP_PER_FOOT = 0.055f
private const val LIP_PER_FOOT = 0.07f
private const val SEAM_PER_GAP = 0.6f

/**
 * The wood frame's width on each side of a bed drawn at [zoom] pixels per foot, at least [minPadding]. The frame
 * sits outside the footprint, so every square is a full foot. Touch handling uses it too.
 */
internal fun framePadding(zoom: Float, minPadding: Float): Float = maxOf(minPadding, zoom * FRAME_PADDING_PER_FOOT)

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
    val width = maxOf(MinSeamGap.toPx(), view.zoom * SEAM_GAP_PER_FOOT) * SEAM_PER_GAP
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
    val planting: PlantingPaint,
    /** Outlines the plantings to clear before a bed can be removed. */
    val cropOutline: Color,
)

/** A planting as the map draws it: its [look] and its area as seen in the bed, turned like the bed. */
internal class DrawnPlanting(val look: PlantingLook, val view: BedArea)

/**
 * Draws a bed's ground filling this scope, which is its footprint, with each planting's area on it. The frame
 * around them is [drawBedFrame]. Areas are drawn through [BedAreas.toView], so a turned bed needs no canvas rotation
 * and crop icons stay upright.
 */
internal fun DrawScope.drawBed(
    bed: Bed,
    plantings: List<DrawnPlanting>,
    paint: BedPaint,
    outlineCrops: Boolean = false,
) {
    val perUnit = size.width / bed.footprint.width / BedArea.UNITS_PER_FOOT
    drawRect(paint.colors.soil)
    for (drawn in plantings) {
        val topLeft = Offset(drawn.view.left * perUnit, drawn.view.top * perUnit)
        val areaSize = Size(drawn.view.width * perUnit, drawn.view.height * perUnit)
        drawPlanting(drawn.look, topLeft, areaSize, paint.planting)
        if (outlineCrops) drawAreaOutline(topLeft, areaSize, paint.cropOutline)
    }
}

/** Outlines an area of [size] pixels at [topLeft] in [color]. */
internal fun DrawScope.drawAreaOutline(topLeft: Offset, size: Size, color: Color) {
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
