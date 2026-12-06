package com.gardeningapp.ui.yard

/** What the map is for right now: planting squares, or arranging one bed. */
sealed interface YardMode {
    data object Garden : YardMode

    /** [bedId] is selected, with its edit tray open. [drag] is set while a finger is moving it. */
    data class Editing(val bedId: Long, val drag: BedDrag? = null) : YardMode

    /** [bedId]'s planted squares are outlined, so the user can clear them before removing the bed. */
    data class Highlight(val bedId: Long) : YardMode
}
