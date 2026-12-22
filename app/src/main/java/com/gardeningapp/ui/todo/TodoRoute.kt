package com.gardeningapp.ui.todo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.ui.planting.PlantingCallbacks
import com.gardeningapp.ui.reminders.ReminderCallbacks

/** The To do tab, wired to its view model. [onGoToGarden] leaves for the map. */
@Composable
fun TodoRoute(
    onGoToGarden: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TodoViewModel = viewModel(factory = TodoViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }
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
            onClearEarlier = viewModel.reminders::clearEarlier,
            onGoToGarden = onGoToGarden,
        )
    }
    val sheetCallbacks = remember(viewModel) {
        PlantingCallbacks.of(viewModel.editor, onClearClick = viewModel.editor::startClearing)
    }
    val reminderCallbacks = remember(viewModel) {
        ReminderCallbacks.of(viewModel.reminders, onCancelPlan = viewModel.editor::startCancelingPlan)
    }
    TodoScreen(
        state = state,
        callbacks = callbacks,
        sheetCallbacks = sheetCallbacks,
        reminderCallbacks = reminderCallbacks,
        onMessageDismiss = viewModel.reminders::dismissMessage,
        onUndo = viewModel.reminders::undo,
        modifier = modifier,
    )
}
