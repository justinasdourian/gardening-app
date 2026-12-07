package com.gardeningapp.ui.app

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.gardeningapp.R
import com.gardeningapp.ui.components.strokeIcon

private const val GARDEN_PATH =
    "M12 21V11M12 11c0-4 3-6 7-6 0 4-3 6-7 6zM12 14c0-3-2.5-5-6-5 0 3 2.5 5 6 5zM5 21h14"
private const val HISTORY_PATH = "M3.5 12a8.5 8.5 0 1 0 2.5-6M3 4v4h4M12 8v4l3 2"

/** The app's top-level screens, in the order the tab bar shows them. */
enum class GardenTab(@param:StringRes val labelRes: Int, val icon: ImageVector) {
    Garden(R.string.tab_garden, strokeIcon("Garden", GARDEN_PATH)),
    History(R.string.tab_history, strokeIcon("History", HISTORY_PATH)),
}
