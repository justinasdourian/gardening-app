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
private const val ROTATE_PATH = "M20 12a8 8 0 1 1-2.3-5.7M20 4v5h-5"
private const val RENAME_PATH = "M4 20h4L19 9l-4-4L4 16v4zM13 7l4 4"
private const val CLOSE_PATH = "M6 6l12 12M18 6L6 18"
private const val DELETE_PATH = "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"
private const val FIT_ALL_PATH = "M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5"

/** Line icons from the yard map design. They're tinted by the `Icon` that shows them, so the color here is unused. */
internal object YardIcons {
    val Add: ImageVector = strokeIcon("Add", ADD_PATH)
    val Remove: ImageVector = strokeIcon("Remove", REMOVE_PATH)
    val Rotate: ImageVector = strokeIcon("Rotate", ROTATE_PATH)
    val Rename: ImageVector = strokeIcon("Rename", RENAME_PATH)
    val Delete: ImageVector = strokeIcon("Delete", DELETE_PATH)
    val Close: ImageVector = strokeIcon("Close", CLOSE_PATH)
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
