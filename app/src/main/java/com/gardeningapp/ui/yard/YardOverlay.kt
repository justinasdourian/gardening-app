package com.gardeningapp.ui.yard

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

/** Shows the dialog for [YardUiState.overlay] and the sheet for [YardUiState.plantingOverlay], or nothing. */
@Composable
fun YardOverlay(
    state: YardUiState,
    callbacks: YardOverlayCallbacks,
    sheetCallbacks: PlantingCallbacks,
    modifier: Modifier = Modifier,
    onFormTopChange: (Float) -> Unit = {},
) {
    PlantingSheets(state, sheetCallbacks, onFormTopChange)
    when (val overlay = state.overlay) {
        Overlay.None -> Unit

        is Overlay.RemoveBed -> state.beds.firstOrNull { it.id == overlay.bedId }?.let { bed ->
            RemoveBedDialog(
                bedName = bed.name,
                hasHistory = overlay.hasHistory,
                onConfirm = callbacks.onRemoveConfirm,
                onCancel = callbacks.onDismiss,
                modifier = modifier,
            )
        }

        is Overlay.RemoveBlocked -> state.beds.firstOrNull { it.id == overlay.bedId }?.let { bed ->
            RemoveBlockedDialog(
                bedName = bed.name,
                counts = state.countsFor(bed),
                onShowPlantings = callbacks.onShowPlantings,
                onDismiss = callbacks.onDismiss,
                modifier = modifier,
            )
        }

        Overlay.YardFull -> YardFullDialog(onDismiss = callbacks.onDismiss, modifier = modifier)

        is Overlay.RenameBed -> RenameBedDialog(
            name = overlay.name,
            errorRes = overlay.errorRes,
            onNameChange = callbacks.onRenameChange,
            onConfirm = callbacks.onRenameConfirm,
            onCancel = callbacks.onDismiss,
            modifier = modifier,
        )
    }
}

/** The planting sheets and dialogs, such as details, the form and clearing. */
@Composable
private fun PlantingSheets(state: YardUiState, callbacks: PlantingCallbacks, onFormTopChange: (Float) -> Unit) {
    when (val overlay = state.plantingOverlay) {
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
            )
        }

        is PlantingOverlay.Notes -> state.plantingById(overlay.plantingId)?.let { planting ->
            NotesEditorRoute(plantingId = planting.id, onClose = callbacks.onDismiss)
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
            onTopChange = onFormTopChange,
        )

        is PlantingOverlay.NewPacket -> PacketFormRoute(
            initialCrop = overlay.form.cropName,
            formKey = NEW_PACKET_KEY_BASE + overlay.openCount,
            onClose = callbacks.onNewPacketClose,
            onSave = { saved -> saved.id?.let(callbacks.onNewPacketSaved) ?: callbacks.onNewPacketClose() },
            onSaveAndAddAnother = {},
            toast = null,
            canAddAnother = false,
        )

        is PlantingOverlay.Clear -> state.plantingById(overlay.plantingId)?.let { planting ->
            if (overlay.isCancelingPlan) {
                CancelPlanDialog(
                    planting = planting,
                    errorRes = overlay.errorRes,
                    onConfirm = callbacks.onClearConfirm,
                    onCancel = callbacks.onClearCancel,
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
                )
            }
        }

        is PlantingOverlay.AmountLeft -> AmountLeftSheet(
            packet = overlay.packet,
            selected = overlay.selected,
            onSelect = callbacks.onAmountLeftChange,
            onSave = callbacks.onAmountLeftSave,
            onSkip = callbacks.onDismiss,
        )
    }
}
