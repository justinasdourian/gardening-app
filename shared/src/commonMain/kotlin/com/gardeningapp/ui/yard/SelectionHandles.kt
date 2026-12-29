package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

private val HandleLength = 36.dp
private val HandleShortest = 14.dp
private val HandleWidth = 14.dp
private val HandleRing = 3.dp

/** A pill's length along a side [side] pixels long: [long], or half a shorter side, never under [short]. */
internal fun handleLength(side: Float, long: Float, short: Float): Float = min(long, max(side / 2, short))

/**
 * Draws a handle at the middle of each side of [box] (in pixels): a white pill lying along the side, ringed in [ring].
 * The touch target is bigger than the pill, and screen readers get actions instead (see [PlantingNudge]).
 */
internal fun DrawScope.drawSelectionHandles(box: Rect, ring: Color) {
    val long = HandleLength.toPx()
    val short = HandleShortest.toPx()
    val width = HandleWidth.toPx()
    val upright = Size(width, handleLength(box.height, long, short))
    val flat = Size(handleLength(box.width, long, short), width)
    drawHandle(Offset(box.left, box.center.y), upright, ring)
    drawHandle(Offset(box.right, box.center.y), upright, ring)
    drawHandle(Offset(box.center.x, box.top), flat, ring)
    drawHandle(Offset(box.center.x, box.bottom), flat, ring)
}

private fun DrawScope.drawHandle(center: Offset, size: Size, ring: Color) {
    val stroke = HandleRing.toPx()
    val topLeft = center - Offset(size.width / 2, size.height / 2)
    val corner = CornerRadius(size.minDimension / 2)
    drawRoundRect(Color.White, topLeft, size, corner)
    drawRoundRect(
        color = ring,
        topLeft = topLeft + Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius((size.minDimension - stroke) / 2),
        style = Stroke(stroke),
    )
}
