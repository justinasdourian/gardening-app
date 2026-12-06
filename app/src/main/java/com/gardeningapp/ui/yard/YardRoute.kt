package com.gardeningapp.ui.yard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** The home screen, wired to its view model. */
@Composable
fun YardRoute(modifier: Modifier = Modifier, viewModel: YardViewModel = viewModel(factory = YardViewModel.Factory)) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
            onFormCancel = viewModel::cancelForm,
            onSave = viewModel::save,
            onRemovedDateChange = viewModel::updateRemovedDate,
            onClearNotesChange = viewModel::updateClearNotes,
            onClearCancel = viewModel::cancelClearing,
            onClearConfirm = viewModel::confirmClear,
            onNewBedNameChange = viewModel::updateNewBedName,
            onNewBedSizeChange = viewModel::updateNewBedSize,
            onNewBedConfirm = viewModel::addBed,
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
        )
    }
    YardScreen(
        state = state,
        onSquareClick = viewModel::selectSquare,
        onAddBedClick = viewModel::startAddingBed,
        onMessageDismiss = viewModel::dismissMessage,
        editCallbacks = editCallbacks,
        overlayCallbacks = overlayCallbacks,
        modifier = modifier,
    )
}
