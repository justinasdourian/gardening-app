package com.gardeningapp.ui.yard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The Garden tab, wired to its view model. [onEditingChange] says when a bed's edit tray is open, and [onLoad]
 * that the yard has been read from the database. [welcomeStart] says when the first-launch welcome plays.
 */
@Composable
fun YardRoute(
    onEditingChange: (Boolean) -> Unit,
    onLoad: () -> Unit,
    welcomeStart: WelcomeStart,
    modifier: Modifier = Modifier,
    viewModel: YardViewModel = viewModel(factory = YardViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isEditing = state.editingBed != null
    val currentOnEditingChange by rememberUpdatedState(onEditingChange)
    LaunchedEffect(isEditing) { currentOnEditingChange(isEditing) }
    val currentOnLoad by rememberUpdatedState(onLoad)
    LaunchedEffect(state.isLoaded) { if (state.isLoaded) currentOnLoad() }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }
    val overlayCallbacks = remember(viewModel) {
        YardOverlayCallbacks(
            onDismiss = viewModel::dismiss,
            onEditClick = viewModel::startEditing,
            onClearClick = viewModel::startClearing,
            onNotesClick = viewModel::startEditingNotes,
            onCropNameChange = viewModel::updateCropName,
            onVarietyChange = viewModel::updateVariety,
            onPlantCountChange = viewModel::updatePlantCount,
            onPlantedDateChange = viewModel::updatePlantedDate,
            onPacketPick = viewModel::pickPacket,
            onFormCancel = viewModel::cancelForm,
            onSave = viewModel::save,
            onRemovedDateChange = viewModel::updateRemovedDate,
            onClearNotesChange = viewModel::updateClearNotes,
            onClearNotesLeave = viewModel::saveClearNotes,
            onClearCancel = viewModel::cancelClearing,
            onClearConfirm = viewModel::confirmClear,
            onAmountLeftChange = viewModel::updateAmountLeft,
            onAmountLeftSave = viewModel::saveAmountLeft,
            onRenameChange = viewModel::updateRename,
            onRenameConfirm = viewModel::confirmRename,
            onShowSquares = viewModel::showSquares,
            onRemoveConfirm = viewModel::confirmRemoving,
        )
    }
    val editCallbacks = remember(viewModel) {
        BedEditCallbacks(
            onEditBed = viewModel::editBed,
            onFinishEditing = viewModel::finishEditing,
            onBedDrag = viewModel::dragBed,
            onBedDrop = viewModel::dropBed,
            onRotate = viewModel::rotateBed,
            onRename = viewModel::startRenamingBed,
            onRemove = viewModel::removeBed,
            onStopHighlighting = viewModel::stopHighlighting,
            onStartAdding = viewModel::startAdding,
            onStartAddingInOpenGround = viewModel::startAddingInOpenGround,
            onMoveAdding = viewModel::moveAdding,
            onResizeAdding = viewModel::resizeAdding,
            onCancelAdding = viewModel::cancelAdding,
            onConfirmAdding = viewModel::confirmAdding,
        )
    }
    YardScreen(
        state = state,
        onSquareClick = viewModel::selectSquare,
        onMessageDismiss = viewModel::dismissMessage,
        editCallbacks = editCallbacks,
        overlayCallbacks = overlayCallbacks,
        modifier = modifier,
        welcomeStart = welcomeStart,
    )
}
