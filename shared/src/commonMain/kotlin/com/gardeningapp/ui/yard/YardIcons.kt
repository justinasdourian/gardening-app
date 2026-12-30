package com.gardeningapp.ui.yard

import androidx.compose.ui.graphics.vector.ImageVector
import com.gardeningapp.ui.components.strokeIcon

// The path data is the design's icon set, which Material's core icons don't cover.
private const val GARDEN_PATH = "M4 5h7v14H4zM15 8l4 4-4 4M19 12h-8"
private const val ADD_PATH = "M12 5v14M5 12h14"
private const val ROTATE_PATH = "M20 12a8 8 0 1 1-2.3-5.7M20 4v5h-5"
private const val RENAME_PATH = "M4 20h4L19 9l-4-4L4 16v4zM13 7l4 4"
private const val CLOSE_PATH = "M6 6l12 12M18 6L6 18"
private const val DELETE_PATH = "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"
private const val NOTICE_PATH = "M12 3a9 9 0 1 0 0 18 9 9 0 1 0 0-18M12 11v6M12 7.5v.5"
private const val BACK_PATH = "M15 5l-7 7 7 7"
private const val FIT_ALL_PATH = "M4 9V4h5M20 9V4h-5M4 15v5h5M20 15v5h-5"

/** Line icons from the yard map design. */
internal object YardIcons {
    val Garden: ImageVector = strokeIcon("MoveToGarden", GARDEN_PATH)
    val Add: ImageVector = strokeIcon("Add", ADD_PATH)
    val Rotate: ImageVector = strokeIcon("Rotate", ROTATE_PATH)
    val Rename: ImageVector = strokeIcon("Rename", RENAME_PATH)
    val Delete: ImageVector = strokeIcon("Delete", DELETE_PATH)
    val Close: ImageVector = strokeIcon("Close", CLOSE_PATH)
    val Notice: ImageVector = strokeIcon("Notice", NOTICE_PATH)
    val Back: ImageVector = strokeIcon("Back", BACK_PATH)
    val FitAll: ImageVector = strokeIcon("FitAll", FIT_ALL_PATH)
}
