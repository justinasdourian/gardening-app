package com.gardeningapp.ui.yard

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPoint

/** Everything the plantings on the map ask for: taps, moving, resizing, the two trays and the screen-reader actions. */
class PlantingMapCallbacks(
    /** A tap on [bedId]'s ground. The magnet's reach and the touch target are in bed units at the current zoom. */
    val onTapGround: (bedId: Long, point: BedPoint, reach: Int, target: Int) -> Unit,
    val onSelect: (plantingId: Long) -> Unit,
    val onDeselect: () -> Unit,
    val onResize: (plantingId: Long, area: BedArea) -> Unit,
    val onResizeNew: (area: BedArea) -> Unit,
    /** A lifted planting was dropped where it fits. */
    val onMove: (plantingId: Long, bedId: Long, area: BedArea) -> Unit,
    val onMoveNew: (bedId: Long, area: BedArea) -> Unit,
    /** A lifted planting was let go over another one. */
    val onDropBlocked: () -> Unit,
    val onMoveToBed: (bedId: Long) -> Unit,
    val onAddFirstOpen: (bedId: Long) -> Unit,
    val onNudge: (PlantingNudge) -> Unit,
    val onNext: () -> Unit,
    val onDetailsClick: () -> Unit,
    val onClearClick: () -> Unit,
) {
    companion object {
        /** Does nothing. For previews and tests. */
        val None = PlantingMapCallbacks(
            onTapGround = { _, _, _, _ -> },
            onSelect = {},
            onDeselect = {},
            onResize = { _, _ -> },
            onResizeNew = {},
            onMove = { _, _, _ -> },
            onMoveNew = { _, _ -> },
            onDropBlocked = {},
            onMoveToBed = {},
            onAddFirstOpen = {},
            onNudge = {},
            onNext = {},
            onDetailsClick = {},
            onClearClick = {},
        )
    }
}
