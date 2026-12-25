package com.gardeningapp.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser

private const val CALYX_GRID = 24f
private const val CALYX_PATH =
    "M12 2l2.2 5.2 5.6-.9-3.9 4.2 2.8 4.9-5.3-1.9L12 19l-1.4-5.5-5.3 1.9 2.8-4.9-3.9-4.2 5.6.9z"

private val calyx: Path by lazy { PathParser().parsePathString(CALYX_PATH).toPath() }

/** Draws the calyx, the green star on top of a tomato, in a square [size] pixels on a side. */
fun DrawScope.drawCalyx(topLeft: Offset, size: Float, color: Color) {
    translate(topLeft.x, topLeft.y) {
        scale(size / CALYX_GRID, pivot = Offset.Zero) { drawPath(calyx, color) }
    }
}
