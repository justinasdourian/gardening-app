package com.gardeningapp.ui.todo

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth

/** Everything the To do screen itself can ask for. The sheets over it have their own callbacks. */
@Immutable
data class TodoCallbacks(
    val onViewChange: (TodoView) -> Unit,
    val onMonthChange: (YearMonth) -> Unit,
    val onDayPick: (LocalDate) -> Unit,
    val onToggle: (key: String) -> Unit,
    val onTick: (reminderId: Long) -> Unit,
    val onFinish: (reminderId: Long) -> Unit,
    val onFinishGroup: (TodoLine) -> Unit,
    val onEdit: (reminderId: Long) -> Unit,
    val onDelete: (reminderId: Long) -> Unit,
    val onCancelPlan: (plantingId: Long) -> Unit,
    val onSeePlanting: (plantingId: Long) -> Unit,
    val onClearEarlier: () -> Unit,
    val onGoToGarden: () -> Unit,
    val onFilter: (gardenId: Long?) -> Unit = {},
) {
    companion object {
        /** Does nothing. For previews and tests. */
        val None = TodoCallbacks(
            onViewChange = {},
            onMonthChange = {},
            onDayPick = {},
            onToggle = {},
            onTick = {},
            onFinish = {},
            onFinishGroup = {},
            onEdit = {},
            onDelete = {},
            onCancelPlan = {},
            onSeePlanting = {},
            onClearEarlier = {},
            onGoToGarden = {},
        )
    }
}
