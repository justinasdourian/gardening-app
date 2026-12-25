package com.gardeningapp.ui.yard

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp

private val DotRadius = 1.1.dp
private val DenseGridMinSpacing = 14.dp
private val MinDotSpacing = 6.dp

/** Dots between sparse spacing: zoomed far out, a dot every five feet keeps the grid readable. */
private const val SPARSE_FEET = 5

/** Draws the yard's one-foot grid as dots, every foot when there's room and every five feet when there isn't. */
internal fun DrawScope.drawDotGrid(zoom: Float, offset: Offset, color: Color) {
    val spacing = if (zoom >= DenseGridMinSpacing.toPx()) zoom else zoom * SPARSE_FEET
    // Zoomed out past this the dots are noise, and drawing thousands of them every frame would stall the UI.
    if (spacing < MinDotSpacing.toPx()) return
    val radius = DotRadius.toPx()
    var x = offset.x.mod(spacing)
    while (x < size.width) {
        var y = offset.y.mod(spacing)
        while (y < size.height) {
            drawCircle(color, radius, Offset(x, y))
            y += spacing
        }
        x += spacing
    }
}
