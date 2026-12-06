package com.gardeningapp.ui.yard

import androidx.compose.runtime.Immutable
import com.gardeningapp.data.BedPlacement

/** What the map and the edit tray can ask of the bed being edited. */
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
) {
    companion object {
        /** Does nothing. For previews and tests. */
        val None = BedEditCallbacks({}, {}, { _, _ -> }, {}, {}, {}, {}, {})
    }
}
