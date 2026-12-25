package com.gardeningapp.ui.reminders

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderSchedule
import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.date_today
import com.gardeningapp.shared.resources.reminder_mark_not_done
import com.gardeningapp.shared.resources.reminder_plant_another_day
import com.gardeningapp.shared.resources.reminder_when_done
import com.gardeningapp.shared.resources.reminder_when_harvest
import com.gardeningapp.shared.resources.reminder_when_last_done
import com.gardeningapp.shared.resources.reminder_when_planned_day
import com.gardeningapp.shared.resources.reminder_when_planted
import com.gardeningapp.shared.resources.reminder_when_reminder_day
import com.gardeningapp.ui.components.MainOutlinedButton
import com.gardeningapp.ui.components.MonthCalendar
import com.gardeningapp.ui.components.ReminderSheetFrame
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Asks which day something happened. One tap on a day finishes it. [reminder] is null for the harvest start. */
@Composable
fun WhenDoneSheet(
    picker: ReminderSheet.PickDay,
    planting: Planting,
    reminder: Reminder?,
    subtitle: String,
    today: LocalDate,
    callbacks: ReminderCallbacks,
    message: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    /** The first day that can be picked, which for a group is when the last of them went in. */
    earliest: LocalDate = planting.plantedDate,
) {
    ReminderSheetFrame(
        title = pickerTitle(picker.kind, reminder, picker.groupIds.size.coerceAtLeast(1)),
        subtitle = subtitle,
        onDismiss = callbacks.onDismiss,
        message = message,
        modifier = modifier,
    ) {
        if (picker.isCalendarShown || reminder == null) {
            val isAnyDay = reminder?.type == ReminderType.Plant
            MonthCalendar(
                month = picker.month,
                selected = shownDay(picker.kind, planting, reminder),
                today = today,
                onPick = callbacks.onPickDay,
                onMonthChange = callbacks.onMonthChange,
                earliest = earliest.takeUnless { isAnyDay },
                // Her own start day can't come after a harvest she logged.
                latest = planting.firstHarvestDate?.takeIf { picker.kind == DayKind.HarvestStart } ?: today,
            )
        } else {
            LikelyDays(planting, reminder, earliest, today, callbacks)
        }
        val hasLog = picker.kind == DayKind.HarvestStart && planting.firstHarvestDate != null
        if (picker.kind != DayKind.Finish && !hasLog) {
            TextButton(onClick = callbacks.onMarkNotDone) { Text(stringResource(Res.string.reminder_mark_not_done)) }
        }
    }
}

/** The reminder's own day, today, or another one. */
@Composable
private fun ColumnScope.LikelyDays(
    planting: Planting,
    reminder: Reminder,
    earliest: LocalDate,
    today: LocalDate,
    callbacks: ReminderCallbacks,
) {
    val due = ReminderSchedule.dueOn(reminder, planting, today)
    val isPlan = reminder.type == ReminderType.Plant
    if (due != null && due < today && (isPlan || due >= earliest)) {
        val note = if (isPlan) Res.string.reminder_when_planned_day else Res.string.reminder_when_reminder_day
        Day(dayDate(due, today), stringResource(note)) { callbacks.onPickDay(due) }
    }
    Day(dayDate(today, today), stringResource(Res.string.date_today)) { callbacks.onPickDay(today) }
    Day(stringResource(Res.string.reminder_plant_another_day), note = null, onClick = callbacks.onShowCalendar)
}

@Composable
private fun Day(label: String, note: String?, onClick: () -> Unit) {
    MainOutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label)
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

@Composable
private fun pickerTitle(kind: DayKind, reminder: Reminder?, count: Int): String = when {
    kind == DayKind.HarvestStart || reminder?.type == ReminderType.Harvest ->
        stringResource(Res.string.reminder_when_harvest)

    reminder?.type == ReminderType.Plant -> pluralStringResource(Res.plurals.reminder_when_planted, count)

    kind == DayKind.Correct && reminder?.everyDays != null -> stringResource(Res.string.reminder_when_last_done)

    else -> stringResource(Res.string.reminder_when_done)
}

private fun shownDay(kind: DayKind, planting: Planting, reminder: Reminder?): LocalDate? = when (kind) {
    DayKind.Finish -> null
    DayKind.Correct -> reminder?.lastDoneDate
    DayKind.HarvestStart -> planting.ownHarvestStartDate
}
