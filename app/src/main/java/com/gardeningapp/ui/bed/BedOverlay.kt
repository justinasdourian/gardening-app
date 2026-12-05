package com.gardeningapp.ui.bed

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Shows the sheet or dialog for [BedUiState.overlay], or nothing. */
@Composable
fun BedOverlay(state: BedUiState, callbacks: BedOverlayCallbacks, modifier: Modifier = Modifier) {
    when (val overlay = state.overlay) {
        Overlay.None -> Unit

        is Overlay.Details -> state.plantings[overlay.square]?.let { planting ->
            PlantingDetailsSheet(
                planting = planting,
                today = state.today,
                onEditClick = callbacks.onEditClick,
                onClearClick = callbacks.onClearClick,
                onDismiss = callbacks.onDismiss,
                modifier = modifier,
            )
        }

        is Overlay.Form -> PlantingFormSheet(
            form = overlay.form,
            today = state.today,
            onCropNameChange = callbacks.onCropNameChange,
            onVarietyChange = callbacks.onVarietyChange,
            onPlantCountChange = callbacks.onPlantCountChange,
            onPlantedDateChange = callbacks.onPlantedDateChange,
            onCancel = callbacks.onFormCancel,
            onSave = callbacks.onSave,
            onDismiss = callbacks.onDismiss,
            modifier = modifier,
        )

        is Overlay.Clear -> state.plantings[overlay.square]?.let { planting ->
            ClearSquareDialog(
                planting = planting,
                removedDate = overlay.removedDate,
                errorRes = overlay.errorRes,
                onRemovedDateChange = callbacks.onRemovedDateChange,
                onConfirm = callbacks.onClearConfirm,
                onCancel = callbacks.onClearCancel,
                modifier = modifier,
            )
        }
    }
}
