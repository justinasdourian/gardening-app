package com.gardeningapp.ui.reminders

import androidx.compose.runtime.Immutable
import com.gardeningapp.data.ReminderType
import java.time.LocalDate
import java.time.YearMonth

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
