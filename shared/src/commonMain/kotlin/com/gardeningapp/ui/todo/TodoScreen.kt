package com.gardeningapp.ui.todo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.tab_todo
import com.gardeningapp.shared.resources.todo_calendar
import com.gardeningapp.shared.resources.todo_list
import com.gardeningapp.ui.components.GardenFilter
import com.gardeningapp.ui.components.GardenOption
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.MessageHost
import com.gardeningapp.ui.components.SettingsButton
import com.gardeningapp.ui.harvests.AnimationAnchor
import com.gardeningapp.ui.harvests.HarvestAnimationLayer
import com.gardeningapp.ui.harvests.HarvestCallbacks
import com.gardeningapp.ui.harvests.HarvestOverlay
import com.gardeningapp.ui.harvests.HarvestSheet
import com.gardeningapp.ui.harvests.endOnTouch
import com.gardeningapp.ui.planting.PlantingCallbacks
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.planting.PlantingSheets
import com.gardeningapp.ui.reminders.ReminderCallbacks
import com.gardeningapp.ui.reminders.ReminderOverlay
import com.gardeningapp.ui.reminders.ReminderSheet
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import com.gardeningapp.ui.timing.TimingCallbacks
import com.gardeningapp.ui.timing.TimingOverlay
import org.jetbrains.compose.resources.stringResource

/** Keeps the Add a packet view models opened here apart from the Garden tab's. */
private const val PACKET_KEY_BASE = 2_000_000

/** Every reminder across the beds, as a list or a calendar, with whichever sheet [state] calls for over it. */
@Composable
fun TodoScreen(
    state: TodoUiState,
    callbacks: TodoCallbacks,
    modifier: Modifier = Modifier,
    sheetCallbacks: PlantingCallbacks = PlantingCallbacks.None,
    reminderCallbacks: ReminderCallbacks = ReminderCallbacks.None,
    onMessageDismiss: (Message) -> Unit = {},
    onUndo: (Message) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    harvestCallbacks: HarvestCallbacks = HarvestCallbacks.None,
    onAnimationFinish: (Long) -> Unit = {},
    timingCallbacks: TimingCallbacks = TimingCallbacks.None,
) {
    val anchor = remember { AnimationAnchor() }
    val detailsAnchor = remember { AnimationAnchor() }
    // Only the sheet or screen on top shows the message.
    val hasHarvestSheet = state.harvestSheet != HarvestSheet.None
    val hasReminderSheet = state.reminderSheet != ReminderSheet.None || hasHarvestSheet
    val isDetailsOpen = state.plantingOverlay is PlantingOverlay.Details
    val messageHost: @Composable (Boolean) -> Unit = { isOnTop ->
        val marked = with(if (isDetailsOpen) detailsAnchor else anchor) { Modifier.marksMessage() }
        MessageHost(state.message.takeIf { isOnTop }, state.today, onMessageDismiss, onUndo, marked)
    }
    Scaffold(
        modifier = modifier.endOnTouch(state.animation, onAnimationFinish),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(WindowInsets.statusBars),
        snackbarHost = { messageHost(!hasReminderSheet && !isDetailsOpen) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.fillMaxSize().statusBarsPadding()) {
                Header(state.view, callbacks.onViewChange, onOpenSettings)
                if (state.gardens.size > 1) {
                    GardenFilter(
                        options = state.gardens.map { GardenOption(it.id, it.name) },
                        selectedId = state.gardenFilter,
                        onPick = callbacks.onFilter,
                        modifier = Modifier.padding(horizontal = Spacing.Large),
                    )
                }
                TodoContent(state, callbacks)
            }
            HarvestAnimationLayer(
                animation = state.animation.takeUnless { isDetailsOpen },
                anchor = anchor,
                onFinish = onAnimationFinish,
            )
        }
        PlantingSheets(
            overlay = state.plantingOverlay,
            plantingById = state::plantingById,
            bedById = state::bedById,
            packets = state.packets,
            book = state.reminderBook,
            today = state.today,
            callbacks = sheetCallbacks,
            reminderCallbacks = reminderCallbacks,
            message = { messageHost(!hasReminderSheet) },
            packetKeyBase = PACKET_KEY_BASE,
            harvests = state.harvests,
            harvestCallbacks = harvestCallbacks,
            detailsAnimation = {
                HarvestAnimationLayer(
                    animation = state.animation,
                    anchor = detailsAnchor,
                    onFinish = onAnimationFinish,
                    modifier = Modifier.matchParentSize(),
                )
            },
            detailsModifier = Modifier.endOnTouch(state.animation, onAnimationFinish),
            timing = state.timing,
            timingCallbacks = timingCallbacks,
        )
        TimingOverlay(state.timing, timingCallbacks)
        ReminderOverlay(
            sheet = state.reminderSheet,
            book = state.reminderBook,
            plantingById = state::plantingById,
            bedById = state::bedById,
            today = state.today,
            callbacks = reminderCallbacks,
            message = { messageHost(!hasHarvestSheet) },
        )
        val harvestPlanting = (state.harvestSheet as? HarvestSheet.Open)?.let { state.plantingById(it.form.plantingId) }
        HarvestOverlay(
            sheet = state.harvestSheet,
            planting = harvestPlanting,
            bedName = harvestPlanting?.let { state.bedById(it.bedId) }?.name.orEmpty(),
            harvests = harvestPlanting?.let { state.harvests[it.id] }.orEmpty(),
            today = state.today,
            callbacks = harvestCallbacks,
            message = { messageHost(true) },
        )
    }
}

@Composable
private fun Header(view: TodoView, onViewChange: (TodoView) -> Unit, onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.Large, vertical = Spacing.Medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(Res.string.tab_todo),
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.weight(1f).padding(horizontal = Spacing.ExtraSmall).semantics { heading() },
            )
            SettingsButton(onClick = onOpenSettings)
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            TodoView.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = view == option,
                    onClick = { onViewChange(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, TodoView.entries.size),
                    icon = {},
                ) {
                    val label = if (option == TodoView.List) Res.string.todo_list else Res.string.todo_calendar
                    Text(stringResource(label))
                }
            }
        }
    }
}

@Composable
private fun TodoContent(state: TodoUiState, callbacks: TodoCallbacks) {
    if (!state.isLoaded) return
    LazyColumn(Modifier.fillMaxSize()) {
        if (state.view == TodoView.Calendar) {
            todoCalendar(state, callbacks)
        } else {
            todoList(state, callbacks)
        }
    }
}

@Preview
@Composable
private fun TodoScreenPreview() {
    GardenTheme {
        TodoScreen(state = TodoPreviewData.state, callbacks = TodoCallbacks.None)
    }
}

@Preview
@Composable
private fun CalendarTodoScreenPreview() {
    GardenTheme {
        TodoScreen(state = TodoPreviewData.state.copy(view = TodoView.Calendar), callbacks = TodoCallbacks.None)
    }
}

@Preview
@Composable
private fun EmptyTodoScreenPreview() {
    GardenTheme {
        TodoScreen(
            state = TodoUiState(isLoaded = true, today = TodoPreviewData.today),
            callbacks = TodoCallbacks.None,
        )
    }
}
