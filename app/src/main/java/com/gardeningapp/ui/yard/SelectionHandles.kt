package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val HandleRadius = 7.dp
private val HandleRing = 2.dp

/**
 * Draws a handle at the middle of each side of [box] (in pixels): a dot of [fill] ringed in [ring]. The touch target
 * is bigger than the dot, and screen readers get actions instead (see [PlantingNudge]).
 */
internal fun DrawScope.drawSelectionHandles(box: Rect, fill: Color, ring: Color) {
    val radius = HandleRadius.toPx()
    val centers = listOf(
        Offset(box.left, box.center.y),
        Offset(box.right, box.center.y),
        Offset(box.center.x, box.top),
        Offset(box.center.x, box.bottom),
    )
    for (center in centers) {
        drawCircle(fill, radius, center)
        drawCircle(ring, radius - HandleRing.toPx() / 2, center, style = Stroke(HandleRing.toPx()))
    }
}
