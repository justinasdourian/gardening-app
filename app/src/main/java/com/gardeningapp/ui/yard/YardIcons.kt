package com.gardeningapp.ui.yard

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

private const val ICON_VIEWPORT = 24f
private const val ICON_STROKE_WIDTH = 2f

// The path data is the design's icon set, which Material's core icons don't cover.
private const val ADD_PATH = "M12 5v14M5 12h14"
private const val REMOVE_PATH = "M5 12h14"
private const val FIT_ALL_PATH = "M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5"

/** Line icons from the yard map design. They're tinted by the `Icon` that shows them, so the color here is unused. */
internal object YardIcons {
    val Add: ImageVector = strokeIcon("Add", ADD_PATH)
    val Remove: ImageVector = strokeIcon("Remove", REMOVE_PATH)
    val FitAll: ImageVector = strokeIcon("FitAll", FIT_ALL_PATH)

    private fun strokeIcon(name: String, pathData: String): ImageVector = ImageVector.Builder(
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
}
