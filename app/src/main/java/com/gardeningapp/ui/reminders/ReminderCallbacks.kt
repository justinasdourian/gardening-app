package com.gardeningapp.ui.reminders

import androidx.compose.runtime.Immutable
import com.gardeningapp.data.ReminderType
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/** Everything reminders can ask for, grouped so screens don't take a dozen lambdas. */
@Immutable
data class ReminderCallbacks(
    val onDismiss: () -> Unit,
    val onOpen: (reminderId: Long) -> Unit,
    val onFinish: (reminderId: Long) -> Unit,
    val onPlantedOnPlan: (reminderId: Long, day: LocalDate) -> Unit,
    val onAnotherDay: (reminderId: Long) -> Unit,
    val onHarvestStartClick: (plantingId: Long) -> Unit,
    val onAdd: (plantingId: Long) -> Unit,
    val onAddType: (ReminderType) -> Unit,
    val onAddCustom: (savedReminderId: Long?) -> Unit,
    val onFormChange: ((EditReminderForm) -> EditReminderForm) -> Unit,
    val onSave: () -> Unit,
    val onLastDoneClick: (reminderId: Long) -> Unit,
    val onSkip: () -> Unit,
    val onDeleteClick: () -> Unit,
    val onDeleteConfirm: () -> Unit,
    val onCancelPlanClick: (plantingId: Long) -> Unit,
    val onPickDay: (LocalDate) -> Unit,
    val onShowCalendar: () -> Unit,
    val onMonthChange: (YearMonth) -> Unit,
    val onMarkNotDone: () -> Unit,
    val onNotifyChange: (plantingId: Long, isNotifying: Boolean) -> Unit,
) {
    companion object {
        /** What the reminder sheets ask of [reminders]. [onCancelPlan] opens the dialog over the planting. */
        fun of(reminders: ReminderEditor, onCancelPlan: (plantingId: Long) -> Unit) = ReminderCallbacks(
            onDismiss = reminders::dismiss,
            onOpen = { reminders.open(it) },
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
                onCancelPlan(it)
            },
            onPickDay = reminders::pickDay,
            onShowCalendar = reminders::showCalendar,
            onMonthChange = reminders::changeMonth,
            onMarkNotDone = reminders::markNotDone,
            onNotifyChange = reminders::setNotifying,
        )

        /** Does nothing. For previews and tests. */
        val None = ReminderCallbacks(
            onDismiss = {},
            onOpen = {},
            onFinish = {},
            onPlantedOnPlan = { _, _ -> },
            onAnotherDay = {},
            onHarvestStartClick = {},
            onAdd = {},
            onAddType = {},
            onAddCustom = {},
            onFormChange = {},
            onSave = {},
            onLastDoneClick = {},
            onSkip = {},
            onDeleteClick = {},
            onDeleteConfirm = {},
            onCancelPlanClick = {},
            onPickDay = {},
            onShowCalendar = {},
            onMonthChange = {},
            onMarkNotDone = {},
            onNotifyChange = { _, _ -> },
        )
    }
}
