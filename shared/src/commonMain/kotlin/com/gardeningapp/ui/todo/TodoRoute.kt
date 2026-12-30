package com.gardeningapp.ui.todo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.ui.harvests.HarvestCallbacks
import com.gardeningapp.ui.harvests.HarvestSheet
import com.gardeningapp.ui.planting.PlantingCallbacks
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.prompt.NotificationPromptRoute
import com.gardeningapp.ui.reminders.ReminderCallbacks
import com.gardeningapp.ui.reminders.ReminderSheet
import com.gardeningapp.ui.timing.TimingCallbacks

/** The To do tab, wired to its view model. [onGoToGarden] leaves for the map and [onOpenSettings] for Settings. */
@Composable
fun TodoRoute(
    onGoToGarden: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    barTaps: Int = 0,
    viewModel: TodoViewModel = viewModel(factory = TodoViewModel.factory(LocalAppContainer.current)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }
    LaunchedEffect(barTaps) { viewModel.openedFromBar(barTaps) }
    val callbacks = remember(viewModel, onGoToGarden) {
        TodoCallbacks(
            onViewChange = viewModel::show,
            onMonthChange = viewModel::showMonth,
            onDayPick = viewModel::showDay,
            onToggle = viewModel::toggle,
            onTick = viewModel::tick,
            onFinish = viewModel.reminders::finish,
            onFinishGroup = viewModel::finishGroup,
            onEdit = { viewModel.reminders.open(it, offersFinish = false) },
            onDelete = viewModel.reminders::askDelete,
            onCancelPlan = viewModel::cancelPlan,
            onSeePlanting = viewModel.editor::showDetails,
            onClearEarlier = { viewModel.reminders.clearEarlier(viewModel.uiState.value.gardenFilter) },
            onGoToGarden = onGoToGarden,
            onFilter = viewModel::showGarden,
        )
    }
    val sheetCallbacks = remember(viewModel) {
        PlantingCallbacks.of(viewModel.editor, onClearClick = viewModel.editor::startClearing)
    }
    val reminderCallbacks = remember(viewModel) {
        ReminderCallbacks.of(viewModel.reminders, onCancelPlan = viewModel.editor::startCancelingPlan)
    }
    val harvestCallbacks = remember(viewModel) { HarvestCallbacks.of(viewModel.harvests) }
    val timingCallbacks = remember(viewModel) { TimingCallbacks.of(viewModel.timing) }
    TodoScreen(
        state = state,
        callbacks = callbacks,
        sheetCallbacks = sheetCallbacks,
        reminderCallbacks = reminderCallbacks,
        onMessageDismiss = viewModel.reminders::dismissMessage,
        onUndo = viewModel::undo,
        modifier = modifier,
        onOpenSettings = onOpenSettings,
        harvestCallbacks = harvestCallbacks,
        onAnimationFinish = viewModel.celebrator::finish,
        timingCallbacks = timingCallbacks,
    )
    // Gardeners who updated with plantings are asked here; new ones after their first planting.
    val isClear = state.plantingOverlay == PlantingOverlay.None && state.reminderSheet == ReminderSheet.None &&
        state.harvestSheet == HarvestSheet.None && state.timing.zoneForm == null
    NotificationPromptRoute(isDue = state.isLoaded && state.hasPlantings && isClear)
}
