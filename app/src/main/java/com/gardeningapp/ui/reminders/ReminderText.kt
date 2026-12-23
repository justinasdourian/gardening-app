package com.gardeningapp.ui.reminders

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.gardeningapp.R
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.components.MessageArg
import com.gardeningapp.ui.components.toDayDate
import com.gardeningapp.ui.components.toShortDate
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private const val DAYS_IN_WEEK = 7

/** The name of a built-in type. A custom reminder has her own words instead. */
@get:StringRes
val ReminderType.labelRes: Int
    get() = when (this) {
        ReminderType.Plant -> R.string.reminder_type_plant
        ReminderType.Harvest -> R.string.reminder_type_harvest
        ReminderType.Thin -> R.string.reminder_type_thin
        ReminderType.Fertilize -> R.string.reminder_type_fertilize
        ReminderType.Custom -> R.string.reminder_new
    }

/** The reminder's name, as a message argument. */
val Reminder.titleArg: Any get() = title ?: MessageArg.Text(type.labelRes)

@Composable
fun reminderTitle(reminder: Reminder): String = reminder.title ?: stringResource(reminder.type.labelRes)

@Composable
fun dayDate(date: LocalDate, today: LocalDate): String = date.toDayDate(withYear = date.year != today.year)

@Composable
fun shortDate(date: LocalDate, today: LocalDate): String = date.toShortDate(withYear = date.year != today.year)

/** "21 days after sowing", or "after planting" for a crop set out as plants. */
@Composable
fun daysAfterPlanting(days: Int, sowing: Sowing): String = pluralStringResource(
    if (sowing == Sowing.Sown) R.plurals.reminder_days_after_sowing else R.plurals.reminder_days_after_planting,
    days,
    days,
)

/** "Every 2 weeks" or "Every 10 days". */
@Composable
fun everyText(days: Int): String = if (days % DAYS_IN_WEEK == 0) {
    pluralStringResource(R.plurals.reminder_every_n_weeks, days / DAYS_IN_WEEK, days / DAYS_IN_WEEK)
} else {
    pluralStringResource(R.plurals.reminder_every_n_days, days, days)
}

/** [everyText] as it reads inside a line: "every 2 weeks". */
@Composable
fun everyInline(days: Int): String = if (days % DAYS_IN_WEEK == 0) {
    pluralStringResource(R.plurals.reminder_every_n_weeks_inline, days / DAYS_IN_WEEK, days / DAYS_IN_WEEK)
} else {
    pluralStringResource(R.plurals.reminder_every_n_days_inline, days, days)
}

/** What a planting's list says about when a reminder falls. A planned crop shows timing, not dates. */
@Composable
fun rowWhen(row: ReminderRow, planting: Planting, today: LocalDate): String {
    val reminder = row.reminder
    val done = reminder.lastDoneDate
    val date = row.date
    return when {
        // A later planted date can pass the done day. It stays stored, and shows again if the date moves back.
        reminder.isFinished && done != null -> if (done < planting.plantedDate) {
            stringResource(R.string.done)
        } else {
            stringResource(R.string.reminder_done_on, dayDate(done, today))
        }

        date == null -> stringResource(R.string.reminder_no_date_yet)

        planting.isPlanned && reminder.type != ReminderType.Plant && !reminder.isFixedDate ->
            daysAfterPlanting(ChronoUnit.DAYS.between(planting.plantedDate, date).toInt(), planting.sowing)

        reminder.type == ReminderType.Harvest -> stringResource(R.string.reminder_around, shortDate(date, today))

        else -> dayDate(date, today)
    }
}
