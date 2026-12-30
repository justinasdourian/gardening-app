package com.gardeningapp.ui.yard

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Shows the dialog for [YardUiState.overlay], or nothing. */
@Composable
fun YardOverlay(state: YardUiState, callbacks: YardOverlayCallbacks, modifier: Modifier = Modifier) {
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

        is Overlay.MoveBed -> state.beds.firstOrNull { it.id == overlay.bedId }?.let { bed ->
            MoveBedSheet(
                bedName = bed.name,
                gardens = state.gardens.filter { it.garden.id != bed.gardenId },
                onPick = callbacks.onMoveBed,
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
