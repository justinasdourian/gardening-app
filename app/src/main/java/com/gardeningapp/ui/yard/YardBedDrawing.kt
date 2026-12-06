package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedSquare
import com.gardeningapp.data.Planting
import com.gardeningapp.data.YardGeometry
import com.gardeningapp.ui.planting.cropInitial
import com.gardeningapp.ui.planting.isPlanned
import com.gardeningapp.ui.theme.GardenColors
import java.time.LocalDate

internal val MinFramePadding = 2.dp
private val MinFrameCorner = 3.dp
private val MinSquareGap = 1.dp
private val MinSquareCorner = 1.dp
private val SelectedOutlineWidth = 3.dp
private val OutlineGap = 3.dp

/** Pixels per foot at which a square is big enough for its crop letter: 28dp, as in the design. */
internal val LettersMinZoom = 28.dp

private const val FRAME_PADDING_PER_FOOT = 0.11f
private const val FRAME_CORNER_PER_FOOT = 0.14f
private const val SQUARE_GAP_PER_FOOT = 0.055f
private const val SQUARE_CORNER_PER_FOOT = 0.08f
private const val PLANNED_OUTLINE_PER_FOOT = 0.03f
private const val LETTER_SIZE_PER_FOOT = 0.38f
private const val PLANNED_DASH_PER_FOOT = 0.25f

/**
 * The wood frame's width on each side of a bed drawn at [zoom] pixels per foot, at least [minPadding]. Touch
 * handling uses it too, so a tap lands on the square it was drawn on.
 */
internal fun framePadding(zoom: Float, minPadding: Float): Float = maxOf(minPadding, zoom * FRAME_PADDING_PER_FOOT)

/** What [drawBed] needs besides the bed itself. */
internal class BedPaint(
    val colors: GardenColors,
    val background: Color,
    /** Outlines the squares to clear before a bed can be removed. */
    val cropOutline: Color,
    val textMeasurer: TextMeasurer,
)

/**
 * Draws a bed filling this scope: wood frame, soil, and one tile per planted square. Squares are drawn at their
 * yard cells through [YardGeometry], so a turned bed needs no canvas rotation and crop letters stay upright.
 */
internal fun DrawScope.drawBed(
    bed: Bed,
    plantings: Map<BedSquare, Planting>,
    today: LocalDate,
    selected: BedSquare?,
    paint: BedPaint,
    outlineCrops: Boolean = false,
) {
    val footprint = bed.footprint
    val zoom = size.width / footprint.width
    val frame = framePadding(zoom, MinFramePadding.toPx())
    val gap = maxOf(MinSquareGap.toPx(), zoom * SQUARE_GAP_PER_FOOT)
    val cellSize = Size((size.width - 2 * frame) / footprint.width, (size.height - 2 * frame) / footprint.height)
    drawRoundRect(
        paint.colors.bedFrame,
        size = size,
        cornerRadius = CornerRadius(maxOf(MinFrameCorner.toPx(), zoom * FRAME_CORNER_PER_FOOT)),
    )
    for (row in 0 until bed.rowCount) {
        for (column in 0 until bed.columnCount) {
            val cell = YardGeometry.squareToYardCell(bed.rowCount, bed.columnCount, bed.placement, row, column)
            val topLeft = Offset(
                frame + (cell.x - footprint.left) * cellSize.width + gap / 2,
                frame + (cell.y - footprint.top) * cellSize.height + gap / 2,
            )
            val square = BedSquare(row, column)
            drawSquare(
                topLeft,
                Size(cellSize.width - gap, cellSize.height - gap),
                zoom,
                plantings[square],
                today,
                paint,
            )
            val squareSize = Size(cellSize.width - gap, cellSize.height - gap)
            if (square == selected) drawSquareOutline(topLeft, squareSize, paint.colors.selectedSquare)
            if (outlineCrops && square in plantings) drawSquareOutline(topLeft, squareSize, paint.cropOutline)
        }
    }
}

private fun DrawScope.drawSquare(
    topLeft: Offset,
    size: Size,
    zoom: Float,
    planting: Planting?,
    today: LocalDate,
    paint: BedPaint,
) {
    val corner = CornerRadius(maxOf(MinSquareCorner.toPx(), zoom * SQUARE_CORNER_PER_FOOT))
    if (planting == null) {
        drawRoundRect(paint.colors.soil, topLeft, size, corner)
        return
    }
    val tint = paint.colors.cropTint(planting.cropId)
    val isPlanned = planting.isPlanned(today)
    drawRoundRect(if (isPlanned) paint.background else tint.container, topLeft, size, corner)
    if (isPlanned) {
        val width = maxOf(1f, zoom * PLANNED_OUTLINE_PER_FOOT)
        val dash = zoom * PLANNED_DASH_PER_FOOT
        drawRoundRect(
            color = tint.content,
            topLeft = topLeft + Offset(width / 2, width / 2),
            size = Size(size.width - width, size.height - width),
            cornerRadius = corner,
            style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash))),
        )
    }
    if (zoom >= LettersMinZoom.toPx()) drawLetter(planting, tint.content, topLeft, size, zoom, paint.textMeasurer)
}

private fun DrawScope.drawLetter(
    planting: Planting,
    color: Color,
    topLeft: Offset,
    size: Size,
    zoom: Float,
    textMeasurer: TextMeasurer,
) {
    val style =
        TextStyle(color = color, fontSize = (zoom * LETTER_SIZE_PER_FOOT).toSp(), fontWeight = FontWeight.Medium)
    val layout = textMeasurer.measure(cropInitial(planting.cropName), style)
    drawText(
        layout,
        topLeft = topLeft + Offset((size.width - layout.size.width) / 2, (size.height - layout.size.height) / 2),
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
internal fun DrawScope.drawBedOutline(color: Color) {
    val width = SelectedOutlineWidth.toPx()
    val gap = OutlineGap.toPx()
    val inset = -(gap + width / 2)
    drawRoundRect(
        color = color,
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(width * 2),
        style = Stroke(width),
    )
}
