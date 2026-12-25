package com.gardeningapp.ui.reminders

import androidx.compose.runtime.Composable
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.done
import com.gardeningapp.shared.resources.reminder_around
import com.gardeningapp.shared.resources.reminder_days_after_planting
import com.gardeningapp.shared.resources.reminder_days_after_sowing
import com.gardeningapp.shared.resources.reminder_done_on
import com.gardeningapp.shared.resources.reminder_every_n_days
import com.gardeningapp.shared.resources.reminder_every_n_days_inline
import com.gardeningapp.shared.resources.reminder_every_n_weeks
import com.gardeningapp.shared.resources.reminder_every_n_weeks_inline
import com.gardeningapp.shared.resources.reminder_new
import com.gardeningapp.shared.resources.reminder_no_date_yet
import com.gardeningapp.shared.resources.reminder_type_fertilize
import com.gardeningapp.shared.resources.reminder_type_harvest
import com.gardeningapp.shared.resources.reminder_type_plant
import com.gardeningapp.shared.resources.reminder_type_thin
import com.gardeningapp.ui.components.MessageArg
import com.gardeningapp.ui.components.toDayDate
import com.gardeningapp.ui.components.toShortDate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val DAYS_IN_WEEK = 7

/** The name of a built-in type. A custom reminder has her own words instead. */
val ReminderType.labelRes: StringResource
    get() = when (this) {
        ReminderType.Plant -> Res.string.reminder_type_plant
        ReminderType.Harvest -> Res.string.reminder_type_harvest
        ReminderType.Thin -> Res.string.reminder_type_thin
        ReminderType.Fertilize -> Res.string.reminder_type_fertilize
        ReminderType.Custom -> Res.string.reminder_new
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
    if (sowing == Sowing.Sown) Res.plurals.reminder_days_after_sowing else Res.plurals.reminder_days_after_planting,
    days,
    days,
)

/** "Every 2 weeks" or "Every 10 days". */
@Composable
fun everyText(days: Int): String = if (days % DAYS_IN_WEEK == 0) {
    pluralStringResource(Res.plurals.reminder_every_n_weeks, days / DAYS_IN_WEEK, days / DAYS_IN_WEEK)
} else {
    pluralStringResource(Res.plurals.reminder_every_n_days, days, days)
}

/** [everyText] as it reads inside a line: "every 2 weeks". */
@Composable
fun everyInline(days: Int): String = if (days % DAYS_IN_WEEK == 0) {
    pluralStringResource(Res.plurals.reminder_every_n_weeks_inline, days / DAYS_IN_WEEK, days / DAYS_IN_WEEK)
} else {
    pluralStringResource(Res.plurals.reminder_every_n_days_inline, days, days)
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
            stringResource(Res.string.done)
        } else {
            stringResource(Res.string.reminder_done_on, dayDate(done, today))
        }

        date == null -> stringResource(Res.string.reminder_no_date_yet)

        planting.isPlanned && reminder.type != ReminderType.Plant && !reminder.isFixedDate ->
            daysAfterPlanting(planting.plantedDate.daysUntil(date), planting.sowing)

        reminder.type == ReminderType.Harvest -> stringResource(Res.string.reminder_around, shortDate(date, today))

        else -> dayDate(date, today)
    }
}
