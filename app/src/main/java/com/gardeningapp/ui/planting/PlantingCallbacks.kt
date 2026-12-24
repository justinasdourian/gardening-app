package com.gardeningapp.ui.planting

import androidx.compose.runtime.Immutable
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.Sowing
import kotlinx.datetime.LocalDate

/** Everything a planting's sheets and dialogs can ask for, grouped so screens don't take a dozen lambdas. */
@Immutable
data class PlantingCallbacks(
    val onDismiss: () -> Unit,
    val onEditClick: () -> Unit,
    val onClearClick: () -> Unit,
    val onNotesClick: () -> Unit,
    val onCropNameChange: (String) -> Unit,
    val onVarietyChange: (String) -> Unit,
    val onSowingChange: (Sowing) -> Unit,
    val onPlantCountChange: (Int) -> Unit,
    val onPlantedDateChange: (LocalDate) -> Unit,
    val onNotesChange: (String) -> Unit,
    val onPacketPick: (packetId: Long) -> Unit,
    val onNewPacketClick: () -> Unit,
    val onNewPacketClose: () -> Unit,
    /** The packet that was just added from the form, to plant from. */
    val onNewPacketSaved: (packetId: Long) -> Unit,
    val onFormCancel: () -> Unit,
    val onSave: () -> Unit,
    val onRemovedDateChange: (LocalDate) -> Unit,
    val onClearNotesChange: (String) -> Unit,
    val onClearNotesLeave: () -> Unit,
    val onClearCancel: () -> Unit,
    val onClearConfirm: () -> Unit,
    val onAmountLeftChange: (SeedAmount) -> Unit,
    val onAmountLeftSave: () -> Unit,
) {
    companion object {
        /** What the planting sheets ask of [editor]. Clearing differs between screens, so [onClearClick] is theirs. */
        fun of(editor: PlantingEditor, onClearClick: () -> Unit) = PlantingCallbacks(
            onDismiss = editor::dismiss,
            onEditClick = editor::startEditing,
            onClearClick = onClearClick,
            onNotesClick = editor::startEditingNotes,
            onCropNameChange = editor::updateCropName,
            onVarietyChange = editor::updateVariety,
            onSowingChange = editor::updateSowing,
            onPlantCountChange = editor::updatePlantCount,
            onPlantedDateChange = editor::updatePlantedDate,
            onNotesChange = editor::updateFormNotes,
            onPacketPick = editor::pickPacket,
            onNewPacketClick = editor::startNewPacket,
            onNewPacketClose = editor::closeNewPacket,
            onNewPacketSaved = editor::addNewPacket,
            onFormCancel = editor::cancelForm,
            onSave = editor::save,
            onRemovedDateChange = editor::updateRemovedDate,
            onClearNotesChange = editor::updateClearNotes,
            onClearNotesLeave = editor::saveClearNotes,
            onClearCancel = editor::cancelClearing,
            onClearConfirm = editor::confirmClear,
            onAmountLeftChange = editor::updateAmountLeft,
            onAmountLeftSave = editor::saveAmountLeft,
        )

        /** Does nothing. For previews and tests. */
        val None = PlantingCallbacks(
            onDismiss = {},
            onEditClick = {},
            onClearClick = {},
            onNotesClick = {},
            onCropNameChange = {},
            onVarietyChange = {},
            onSowingChange = {},
            onPlantCountChange = {},
            onPlantedDateChange = {},
            onNotesChange = {},
            onPacketPick = {},
            onNewPacketClick = {},
            onNewPacketClose = {},
            onNewPacketSaved = {},
            onFormCancel = {},
            onSave = {},
            onRemovedDateChange = {},
            onClearNotesChange = {},
            onClearNotesLeave = {},
            onClearCancel = {},
            onClearConfirm = {},
            onAmountLeftChange = {},
            onAmountLeftSave = {},
        )
    }
}
