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
import com.gardeningapp.ui.planting.PlantingCallbacks
import com.gardeningapp.ui.reminders.ReminderCallbacks

/**
 * The Garden tab's map, wired to its view model. [onTabBarHiddenChange] says when a tray for a bed or a planting is
 * open, and [onLoad] that the yard has been read from the database. [welcomeStart] says when the first-launch welcome
 * plays.
 */
@Composable
fun YardRoute(
    onTabBarHiddenChange: (Boolean) -> Unit,
    onLoad: () -> Unit,
    welcomeStart: WelcomeStart,
    modifier: Modifier = Modifier,
    viewModel: YardViewModel = viewModel(factory = YardViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isTrayOpen = state.isTrayOpen
    val currentOnTabBarHidden by rememberUpdatedState(onTabBarHiddenChange)
    LaunchedEffect(isTrayOpen) { currentOnTabBarHidden(isTrayOpen) }
    val currentOnLoad by rememberUpdatedState(onLoad)
    LaunchedEffect(state.isLoaded) { if (state.isLoaded) currentOnLoad() }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }
    val overlayCallbacks = remember(viewModel) {
        YardOverlayCallbacks(
            onDismiss = viewModel::dismiss,
            onRenameChange = viewModel::updateRename,
            onRenameConfirm = viewModel::confirmRename,
            onShowPlantings = viewModel::showPlantings,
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
    val plantingCallbacks = remember(viewModel) { plantingMapCallbacks(viewModel) }
    val sheetCallbacks = remember(viewModel) { plantingSheetCallbacks(viewModel) }
    val reminderCallbacks = remember(viewModel) { reminderCallbacks(viewModel) }
    YardScreen(
        state = state,
        onMessageDismiss = viewModel.reminders::dismissMessage,
        onUndo = viewModel.reminders::undo,
        editCallbacks = editCallbacks,
        plantingCallbacks = plantingCallbacks,
        overlayCallbacks = overlayCallbacks,
        sheetCallbacks = sheetCallbacks,
        reminderCallbacks = reminderCallbacks,
        modifier = modifier,
        welcomeStart = welcomeStart,
    )
}

private fun plantingMapCallbacks(viewModel: YardViewModel) = PlantingMapCallbacks(
    onTapGround = viewModel.selection::tapGround,
    onSelect = viewModel.selection::select,
    onDeselect = viewModel.selection::deselect,
    onResize = viewModel.mover::resize,
    onResizeNew = viewModel.selection::resizeNew,
    onMove = viewModel.mover::move,
    onMoveNew = viewModel.selection::moveNew,
    onDropBlocked = viewModel.selection::refuseDrop,
    onMoveToBed = viewModel.selection::moveToBed,
    onAddFirstOpen = viewModel.selection::addFirstOpen,
    onNudge = viewModel.selection::nudge,
    onNext = viewModel.selection::next,
    onDetailsClick = viewModel.selection::showDetails,
    onClearClick = viewModel.selection::startClearing,
)

private fun plantingSheetCallbacks(viewModel: YardViewModel): PlantingCallbacks {
    val editor = viewModel.editor
    return PlantingCallbacks(
        onDismiss = editor::dismiss,
        onEditClick = editor::startEditing,
        onClearClick = viewModel.selection::startClearing,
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
}

private fun reminderCallbacks(viewModel: YardViewModel): ReminderCallbacks {
    val reminders = viewModel.reminders
    return ReminderCallbacks(
        onDismiss = reminders::dismiss,
        onOpen = reminders::open,
        onFinish = reminders::finish,
        onPlantedOnPlan = reminders::finishOn,
        onAnotherDay = { reminders.askDay(it, isCalendarShown = true) },
        onHarvestStartClick = reminders::showHarvestStart,
        onAdd = reminders::add,
        onAddType = reminders::addType,
        onAddCustom = reminders::addCustom,
        onFormChange = reminders::change,
        onSave = reminders::save,
        onLastDoneClick = reminders::showLastDone,
        onSkip = reminders::skip,
        onDeleteClick = reminders::askDelete,
        onDeleteConfirm = reminders::confirmDelete,
        onCancelPlanClick = {
            reminders.dismiss()
            viewModel.editor.startCancelingPlan(it)
        },
        onPickDay = reminders::pickDay,
        onShowCalendar = reminders::showCalendar,
        onMonthChange = reminders::changeMonth,
        onMarkNotDone = reminders::markNotDone,
        onNotifyChange = reminders::setNotifying,
    )
}
