package com.gardeningapp.ui.yard

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardGeometry
import com.gardeningapp.data.YardRect

/** What the map is for right now: looking at beds, placing a bed or a planting, or arranging one bed. */
sealed interface YardMode {
    data object Garden : YardMode

    /**
     * A new bed is being placed: an outline of [rowCount] by [columnCount] feet with its top-left corner at
     * [placement], and the add-a-bed panel under it. [name] is empty until the default name has loaded.
     */
    data class Adding(
        val placement: BedPlacement,
        val rowCount: Int,
        val columnCount: Int,
        val name: String = "",
        val isSaving: Boolean = false,
    ) : YardMode {
        val footprint: YardRect get() = YardGeometry.footprint(rowCount, columnCount, placement)

        companion object {
            const val DEFAULT_COLUMNS = 4
            const val DEFAULT_ROWS = 8

            /** The placement of a [rowCount] by [columnCount] bed whose middle is the yard cell [cell]. */
            fun centeredOn(cell: YardCell, rowCount: Int, columnCount: Int) = BedPlacement(
                (cell.x - columnCount / 2).coerceIn(-YardGeometry.MAX_COORDINATE, YardGeometry.MAX_COORDINATE),
                (cell.y - rowCount / 2).coerceIn(-YardGeometry.MAX_COORDINATE, YardGeometry.MAX_COORDINATE),
            )
        }
    }

    /** [bedId] is selected, with its edit tray open. [drag] is set while a finger is moving it. */
    data class Editing(val bedId: Long, val drag: BedDrag? = null) : YardMode

    /** [bedId]'s plantings are outlined, so the user can clear them before removing the bed. */
    data class Highlight(val bedId: Long) : YardMode

    /** [plantingId] has its handles and tray. [highlightedBedId] is the bed still being emptied, if any. */
    data class PlantingSelected(val plantingId: Long, val highlightedBedId: Long? = null) : YardMode

    /** A new planting covering [area] of [bedId] is being sized, before its form. */
    data class NewPlanting(val bedId: Long, val area: BedArea) : YardMode
}
