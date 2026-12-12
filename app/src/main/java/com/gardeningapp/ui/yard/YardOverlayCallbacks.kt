package com.gardeningapp.ui.yard

import androidx.compose.runtime.Immutable
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.YardCell
import java.time.LocalDate

/** Everything the yard's sheets and dialogs can ask for, grouped so screens don't take a dozen lambdas. */
@Immutable
data class YardOverlayCallbacks(
    val onDismiss: () -> Unit,
    val onEditClick: () -> Unit,
    val onClearClick: () -> Unit,
    val onNotesClick: () -> Unit,
    val onCropNameChange: (String) -> Unit,
    val onVarietyChange: (String) -> Unit,
    val onPlantCountChange: (Int) -> Unit,
    val onPlantedDateChange: (LocalDate) -> Unit,
    val onPacketPick: (packetId: Long) -> Unit,
    val onFormCancel: () -> Unit,
    val onSave: () -> Unit,
    val onRemovedDateChange: (LocalDate) -> Unit,
    val onClearNotesChange: (String) -> Unit,
    val onClearNotesLeave: () -> Unit,
    val onClearCancel: () -> Unit,
    val onClearConfirm: () -> Unit,
    val onAmountLeftChange: (SeedAmount) -> Unit,
    val onAmountLeftSave: () -> Unit,
    val onNewBedNameChange: (String) -> Unit,
    val onNewBedSizeChange: (width: Int, length: Int) -> Unit,
    val onNewBedConfirm: (near: YardCell) -> Unit,
    val onRenameChange: (String) -> Unit,
    val onRenameConfirm: () -> Unit,
    val onShowSquares: () -> Unit,
    val onRemoveConfirm: () -> Unit,
) {
    companion object {
        /** Does nothing. For previews and tests. */
        val None = YardOverlayCallbacks(
            onDismiss = {},
            onEditClick = {},
            onClearClick = {},
            onNotesClick = {},
            onCropNameChange = {},
            onVarietyChange = {},
            onPlantCountChange = {},
            onPlantedDateChange = {},
            onPacketPick = {},
            onFormCancel = {},
            onSave = {},
            onRemovedDateChange = {},
            onClearNotesChange = {},
            onClearNotesLeave = {},
            onClearCancel = {},
            onClearConfirm = {},
            onAmountLeftChange = {},
            onAmountLeftSave = {},
            onNewBedNameChange = {},
            onNewBedSizeChange = { _, _ -> },
            onNewBedConfirm = {},
            onRenameChange = {},
            onRenameConfirm = {},
            onShowSquares = {},
            onRemoveConfirm = {},
        )
    }
}
