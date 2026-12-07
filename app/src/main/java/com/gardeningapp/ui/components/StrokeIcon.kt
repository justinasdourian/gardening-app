package com.gardeningapp.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

private const val ICON_VIEWPORT = 24f
private const val ICON_STROKE_WIDTH = 2f

/**
 * A line icon from the designs, which Material's core icons don't cover. [pathData] is drawn on a 24 × 24 grid.
 * The `Icon` that shows it tints it, so the color here is unused.
 */
fun strokeIcon(name: String, pathData: String): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = ICON_VIEWPORT.dp,
    defaultHeight = ICON_VIEWPORT.dp,
    viewportWidth = ICON_VIEWPORT,
    viewportHeight = ICON_VIEWPORT,
).addPath(
    pathData = PathParser().parsePathString(pathData).toNodes(),
    stroke = SolidColor(Color.Black),
    strokeLineWidth = ICON_STROKE_WIDTH,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
).build()
