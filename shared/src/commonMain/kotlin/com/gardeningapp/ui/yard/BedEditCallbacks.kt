package com.gardeningapp.ui.yard

import androidx.compose.runtime.Immutable
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.YardCell

/** What the map, the edit tray and the add-a-bed panel can ask of the beds. */
@Immutable
data class BedEditCallbacks(
    /** Selects a bed and opens its tray. */
    val onEditBed: (bedId: Long) -> Unit,
    val onFinishEditing: () -> Unit,
    /** A finger is holding the bed with its corner snapped to [BedPlacement]. */
    val onBedDrag: (bedId: Long, placement: BedPlacement) -> Unit,
    val onBedDrop: () -> Unit,
    val onRotate: () -> Unit,
    val onRename: () -> Unit,
    /** Asks to remove the bed being edited. */
    val onRemove: () -> Unit,
    val onStopHighlighting: () -> Unit,
    /** Opens the new-bed outline centered on a yard cell. */
    val onStartAdding: (YardCell) -> Unit,
    /** Opens the new-bed outline at the open spot nearest a yard cell, for the TalkBack action. */
    val onStartAddingInOpenGround: (YardCell) -> Unit,
    /** The outline's top-left corner snapped to a new cell. */
    val onMoveAdding: (BedPlacement) -> Unit,
    val onResizeAdding: (width: Int, length: Int) -> Unit,
    val onCancelAdding: () -> Unit,
    val onConfirmAdding: () -> Unit,
    /** Asks to move the bed being edited to another garden. */
    val onMoveToGarden: () -> Unit = {},
) {
    companion object {
        /** Does nothing. For previews and tests. */
        val None = BedEditCallbacks(
            onEditBed = {},
            onFinishEditing = {},
            onBedDrag = { _, _ -> },
            onBedDrop = {},
            onRotate = {},
            onRename = {},
            onRemove = {},
            onStopHighlighting = {},
            onStartAdding = {},
            onStartAddingInOpenGround = {},
            onMoveAdding = {},
            onResizeAdding = { _, _ -> },
            onCancelAdding = {},
            onConfirmAdding = {},
        )
    }
}
