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
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.notifications.PlantingLink
import com.gardeningapp.ui.components.HideTabBarWhile
import com.gardeningapp.ui.harvests.HarvestCallbacks
import com.gardeningapp.ui.planting.PlantingCallbacks
import com.gardeningapp.ui.prompt.NotificationPromptRoute
import com.gardeningapp.ui.reminders.ReminderCallbacks
import com.gardeningapp.ui.timing.TimingCallbacks

/**
 * The Garden tab's map, wired to its view model. [onTabBarHiddenProvide] lets the shell ask whether a tray for a bed or a
 * planting is open, and [onLoad] that the yard has been read from the database. [welcomeStart] says when the first-launch welcome
 * plays, [onOpenTodo] is a tap on the next reminder's bar, [onOpenSettings] on the cog and [onSwitchGarden] on the
 * garden's name. [link] is a planting a
 * notification asked for, reported through [onLinkOpen] once opened.
 */
@Composable
fun YardRoute(
    onTabBarHiddenProvide: (() -> Boolean) -> Unit,
    onLoad: () -> Unit,
    welcomeStart: WelcomeStart,
    onOpenTodo: () -> Unit,
    onOpenSettings: () -> Unit,
    link: PlantingLink?,
    onLinkOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onSwitchGarden: () -> Unit = {},
    viewModel: YardViewModel = viewModel(factory = YardViewModel.factory(LocalAppContainer.current)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HideTabBarWhile(onTabBarHiddenProvide) { state.isTrayOpen }
    val currentOnLoad by rememberUpdatedState(onLoad)
    LaunchedEffect(state.isLoaded) { if (state.isLoaded) currentOnLoad() }
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }
    val currentOnLinkOpen by rememberUpdatedState(onLinkOpen)
    LaunchedEffect(link) {
        if (link != null) {
            viewModel.open(link)
            currentOnLinkOpen()
        }
    }
    val overlayCallbacks = remember(viewModel) {
        YardOverlayCallbacks(
            onDismiss = viewModel::dismiss,
            onRenameChange = viewModel::updateRename,
            onRenameConfirm = viewModel::confirmRename,
            onShowPlantings = viewModel::showPlantings,
            onRemoveConfirm = viewModel::confirmRemoving,
            onMoveBed = viewModel::moveBed,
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
            onMoveToGarden = viewModel::startMovingBed,
        )
    }
    val plantingCallbacks = remember(viewModel) { plantingMapCallbacks(viewModel) }
    val sheetCallbacks = remember(viewModel) {
        PlantingCallbacks.of(viewModel.editor, onClearClick = viewModel.selection::startClearing)
    }
    val reminderCallbacks = remember(viewModel) {
        ReminderCallbacks.of(viewModel.reminders, onCancelPlan = viewModel.editor::startCancelingPlan)
    }
    val harvestCallbacks = remember(viewModel) { HarvestCallbacks.of(viewModel.harvests) }
    val timingCallbacks = remember(viewModel) { TimingCallbacks.of(viewModel.timing) }
    YardScreen(
        state = state,
        onMessageDismiss = viewModel.reminders::dismissMessage,
        onUndo = viewModel::undo,
        editCallbacks = editCallbacks,
        plantingCallbacks = plantingCallbacks,
        overlayCallbacks = overlayCallbacks,
        sheetCallbacks = sheetCallbacks,
        reminderCallbacks = reminderCallbacks,
        modifier = modifier,
        welcomeStart = welcomeStart,
        onOpenTodo = onOpenTodo,
        onOpenSettings = onOpenSettings,
        onSwitchGarden = onSwitchGarden,
        harvestCallbacks = harvestCallbacks,
        onAnimationFinish = viewModel.celebrator::finish,
        timingCallbacks = timingCallbacks,
    )
    NotificationPromptRoute(isDue = state.isAskDue)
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
