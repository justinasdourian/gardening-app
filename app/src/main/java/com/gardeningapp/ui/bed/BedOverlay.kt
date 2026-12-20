package com.gardeningapp.ui.bed

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import com.gardeningapp.ui.notes.NotesEditorRoute
import com.gardeningapp.ui.planting.AmountLeftSheet
import com.gardeningapp.ui.planting.CancelPlanDialog
import com.gardeningapp.ui.planting.ClearSquareSheet
import com.gardeningapp.ui.planting.PlantingCallbacks
import com.gardeningapp.ui.planting.PlantingDetailsSheet
import com.gardeningapp.ui.planting.PlantingFormSheet
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.seeds.PacketFormRoute

/** Keeps the packet form's view models apart from the Seeds tab's, which count up from zero. */
private const val NEW_PACKET_KEY_BASE = 1_000_000

/** Shows the sheet or dialog for [BedUiState.overlay], or nothing. */
@Composable
fun BedOverlay(state: BedUiState, callbacks: PlantingCallbacks, modifier: Modifier = Modifier) {
    when (val overlay = state.overlay) {
        PlantingOverlay.None -> Unit

        is PlantingOverlay.Details -> state.plantingById(overlay.plantingId)?.let { planting ->
            PlantingDetailsSheet(
                planting = planting,
                packet = planting.seedPacketId?.let { state.packets[it] },
                today = state.today,
                onEditClick = callbacks.onEditClick,
                onClearClick = callbacks.onClearClick,
                onNotesClick = callbacks.onNotesClick,
                onDismiss = callbacks.onDismiss,
                modifier = modifier,
            )
        }

        is PlantingOverlay.Notes -> state.plantingById(overlay.plantingId)?.let { planting ->
            NotesEditorRoute(plantingId = planting.id, onClose = callbacks.onDismiss, modifier = modifier)
        }

        is PlantingOverlay.Form -> PlantingFormSheet(
            form = overlay.form,
            today = state.today,
            onCropNameChange = callbacks.onCropNameChange,
            onVarietyChange = callbacks.onVarietyChange,
            onSowingChange = callbacks.onSowingChange,
            onPlantCountChange = callbacks.onPlantCountChange,
            onPlantedDateChange = callbacks.onPlantedDateChange,
            onNotesChange = callbacks.onNotesChange,
            onPacketPick = callbacks.onPacketPick,
            onNewPacketClick = callbacks.onNewPacketClick,
            onCancel = callbacks.onFormCancel,
            onSave = callbacks.onSave,
            onDismiss = callbacks.onDismiss,
            modifier = modifier,
        )

        is PlantingOverlay.NewPacket -> PacketFormRoute(
            initialCrop = overlay.form.cropName,
            formKey = NEW_PACKET_KEY_BASE + overlay.openCount,
            onClose = callbacks.onNewPacketClose,
            onSave = { saved -> saved.id?.let(callbacks.onNewPacketSaved) ?: callbacks.onNewPacketClose() },
            onSaveAndAddAnother = {},
            toast = null,
            canAddAnother = false,
            modifier = modifier,
        )

        is PlantingOverlay.Clear -> state.plantingById(overlay.plantingId)?.let { planting ->
            if (overlay.isCancelingPlan) {
                CancelPlanDialog(
                    planting = planting,
                    errorRes = overlay.errorRes,
                    onConfirm = callbacks.onClearConfirm,
                    onCancel = callbacks.onClearCancel,
                    modifier = modifier,
                )
            } else {
                LifecycleStartEffect(overlay.plantingId) {
                    onStopOrDispose { callbacks.onClearNotesLeave() }
                }
                ClearSquareSheet(
                    planting = planting,
                    removedDate = overlay.removedDate,
                    latestDate = overlay.latestDate,
                    notes = overlay.notes,
                    today = state.today,
                    errorRes = overlay.errorRes,
                    onRemovedDateChange = callbacks.onRemovedDateChange,
                    onNotesChange = callbacks.onClearNotesChange,
                    onNotesLeave = callbacks.onClearNotesLeave,
                    onConfirm = callbacks.onClearConfirm,
                    onCancel = callbacks.onClearCancel,
                    modifier = modifier,
                )
            }
        }

        is PlantingOverlay.AmountLeft -> AmountLeftSheet(
            packet = overlay.packet,
            selected = overlay.selected,
            onSelect = callbacks.onAmountLeftChange,
            onSave = callbacks.onAmountLeftSave,
            onSkip = callbacks.onDismiss,
            modifier = modifier,
        )
    }
}
