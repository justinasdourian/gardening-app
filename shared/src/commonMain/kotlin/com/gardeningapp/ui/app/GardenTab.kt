package com.gardeningapp.ui.app

import androidx.compose.ui.graphics.vector.ImageVector
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.tab_garden
import com.gardeningapp.shared.resources.tab_history
import com.gardeningapp.shared.resources.tab_seeds
import com.gardeningapp.shared.resources.tab_todo
import com.gardeningapp.ui.components.strokeIcon
import org.jetbrains.compose.resources.StringResource

private const val SEEDS_PATH =
    "M5 7l1.75-2 1.75 2 1.75-2 1.75 2 1.75-2 1.75 2 1.75-2 1.75 2V20a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1z" +
        "M9 14.5c0-2 1.5-3.5 3-4 1.5.5 3 2 3 4s-1.5 3-3 3-3-1-3-3z"
private const val GARDEN_PATH =
    "M12 21V11M12 11c0-4 3-6 7-6 0 4-3 6-7 6zM12 14c0-3-2.5-5-6-5 0 3 2.5 5 6 5zM5 21h14"
private const val TODO_PATH = "M5 6h14v14H5zM5 10h14M9 3.5V7M15 3.5V7M9 15l2 2 4-4"
private const val HISTORY_PATH =
    "M7.5 5h11v16h-11a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM5.5 19a2 2 0 0 1 2-2h11" +
        "M10 14c0-3 1.75-4.75 4.75-4.75 0 3-1.75 4.75-4.75 4.75zM10 14l2.25-2.25"

/** The app's top-level screens, in the order the tab bar shows them. The app opens on [Garden]. */
enum class GardenTab(val labelRes: StringResource, val icon: ImageVector) {
    Seeds(Res.string.tab_seeds, strokeIcon("Seeds", SEEDS_PATH)),
    Garden(Res.string.tab_garden, strokeIcon("Garden", GARDEN_PATH)),
    Todo(Res.string.tab_todo, strokeIcon("To do", TODO_PATH)),
    History(Res.string.tab_history, strokeIcon("History", HISTORY_PATH)),
}
