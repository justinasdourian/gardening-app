package com.gardeningapp.ui.yard

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import com.gardeningapp.data.YardCell
import com.gardeningapp.ui.notes.NotesEditorRoute
import com.gardeningapp.ui.planting.AmountLeftSheet
import com.gardeningapp.ui.planting.CancelPlanDialog
import com.gardeningapp.ui.planting.ClearSquareSheet
import com.gardeningapp.ui.planting.PlantingDetailsSheet
import com.gardeningapp.ui.planting.PlantingFormSheet

/** Shows the sheet or dialog for [YardUiState.overlay], or nothing. [centerCell] is where a new bed appears. */
@Composable
fun YardOverlay(
    state: YardUiState,
    callbacks: YardOverlayCallbacks,
    centerCell: () -> YardCell,
    modifier: Modifier = Modifier,
) {
    when (val overlay = state.overlay) {
        Overlay.None -> Unit

        is Overlay.Details -> state.plantingAt(overlay.square)?.let { planting ->
            PlantingDetailsSheet(
                planting = planting,
                today = state.today,
                onEditClick = callbacks.onEditClick,
                onClearClick = callbacks.onClearClick,
                onNotesClick = callbacks.onNotesClick,
                onDismiss = callbacks.onDismiss,
                modifier = modifier,
            )
        }

        is Overlay.Notes -> state.plantingAt(overlay.square)?.let { planting ->
            NotesEditorRoute(plantingId = planting.id, onClose = callbacks.onDismiss, modifier = modifier)
        }

        is Overlay.Form -> PlantingFormSheet(
            form = overlay.form,
            today = state.today,
            onCropNameChange = callbacks.onCropNameChange,
            onVarietyChange = callbacks.onVarietyChange,
            onPlantCountChange = callbacks.onPlantCountChange,
            onPlantedDateChange = callbacks.onPlantedDateChange,
            onPacketPick = callbacks.onPacketPick,
            onCancel = callbacks.onFormCancel,
            onSave = callbacks.onSave,
            onDismiss = callbacks.onDismiss,
            modifier = modifier,
        )

        is Overlay.Clear -> state.plantingAt(overlay.square)?.let { planting ->
            if (overlay.isCancelingPlan) {
                CancelPlanDialog(
                    planting = planting,
                    errorRes = overlay.errorRes,
                    onConfirm = callbacks.onClearConfirm,
                    onCancel = callbacks.onClearCancel,
                    modifier = modifier,
                )
            } else {
                LifecycleStartEffect(overlay.square) {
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

        is Overlay.AmountLeft -> AmountLeftSheet(
            packet = overlay.packet,
            selected = overlay.selected,
            currentYear = state.today.year,
            onSelect = callbacks.onAmountLeftChange,
            onSave = callbacks.onAmountLeftSave,
            onSkip = callbacks.onDismiss,
            modifier = modifier,
        )

        is Overlay.AddBed -> AddBedSheet(
            form = overlay.form,
            onNameChange = callbacks.onNewBedNameChange,
            onSizeChange = callbacks.onNewBedSizeChange,
            onCancel = callbacks.onDismiss,
            onConfirm = { callbacks.onNewBedConfirm(centerCell()) },
            modifier = modifier,
        )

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
                onShowSquares = callbacks.onShowSquares,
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
