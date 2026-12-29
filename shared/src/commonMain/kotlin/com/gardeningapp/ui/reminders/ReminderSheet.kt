package com.gardeningapp.ui.reminders

import kotlinx.datetime.YearMonth

/** The reminder sheet or dialog on top of everything else. Only one at a time. */
sealed interface ReminderSheet {
    data object None : ReminderSheet

    data class Edit(val form: EditReminderForm) : ReminderSheet

    data class Add(val plantingId: Long) : ReminderSheet

    /** Asks which day something happened. A tap on a day answers it. */
    data class PickDay(
        val plantingId: Long,
        /** Null when correcting the day harvesting started. */
        val reminderId: Long?,
        val kind: DayKind,
        val month: YearMonth,
        /** False while the likely days are offered first. */
        val isCalendarShown: Boolean,
        /** Every reminder a group line finishes at once, [reminderId] first. Empty for one reminder. */
        val groupIds: List<Long> = emptyList(),
    ) : ReminderSheet

    data class ConfirmDelete(val plantingId: Long, val reminderId: Long) : ReminderSheet
}

/** What picking a day in [ReminderSheet.PickDay] does. */
enum class DayKind {
    /** Marks the reminder done that day. */
    Finish,

    /** Corrects the day it was last done. */
    Correct,

    /** Corrects the day harvesting started. */
    HarvestStart,
}
