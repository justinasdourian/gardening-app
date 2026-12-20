package com.gardeningapp.ui.bed

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.ui.planting.PlantingCallbacks

/** The close-up of bed [bedId], wired to its view model. [onBack] returns to the map, and also fires if the bed is gone. */
@Composable
fun BedRoute(
    bedId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BedViewModel = viewModel(key = "bed$bedId", factory = BedViewModel.factory(bedId)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val viewport = rememberSaveable(saver = BedViewport.Saver) { BedViewport() }
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(state.isLoaded, state.bed) { if (state.isLoaded && state.bed == null) currentOnBack() }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }
    val plantingCallbacks = remember(viewModel) {
        PlantingCallbacks(
            onDismiss = viewModel::dismiss,
            onEditClick = viewModel::startEditing,
            onClearClick = viewModel::startClearingSelected,
            onNotesClick = viewModel::startEditingNotes,
            onCropNameChange = viewModel::updateCropName,
            onVarietyChange = viewModel::updateVariety,
            onSowingChange = viewModel::updateSowing,
            onPlantCountChange = viewModel::updatePlantCount,
            onPlantedDateChange = viewModel::updatePlantedDate,
            onNotesChange = viewModel::updateFormNotes,
            onPacketPick = viewModel::pickPacket,
            onNewPacketClick = viewModel::startNewPacket,
            onNewPacketClose = viewModel::closeNewPacket,
            onNewPacketSaved = viewModel::addNewPacket,
            onFormCancel = viewModel::cancelForm,
            onSave = viewModel::save,
            onRemovedDateChange = viewModel::updateRemovedDate,
            onClearNotesChange = viewModel::updateClearNotes,
            onClearNotesLeave = viewModel::saveClearNotes,
            onClearCancel = viewModel::cancelClearing,
            onClearConfirm = viewModel::confirmClear,
            onAmountLeftChange = viewModel::updateAmountLeft,
            onAmountLeftSave = viewModel::saveAmountLeft,
        )
    }
    val callbacks = remember(viewModel, onBack) {
        BedCallbacks(
            onBack = onBack,
            onTap = viewModel::tap,
            onDrawn = viewModel::drawn,
            onChangeArea = viewModel::changeArea,
            onSelect = viewModel::select,
            onDeselect = viewModel::deselect,
            onDetailsClick = viewModel::showDetails,
            onClearClick = viewModel::startClearingSelected,
            onNudge = viewModel::nudgeSelected,
            onAddFirstOpen = viewModel::addFirstOpenPlanting,
            onMessageDismiss = viewModel::dismissMessage,
        )
    }
    BedScreen(state, viewport, callbacks, plantingCallbacks, modifier)
}
