package com.gardeningapp.ui.reminders

import androidx.annotation.StringRes
import com.gardeningapp.R
import com.gardeningapp.data.plusDays
import com.gardeningapp.data.plusWeeks
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber

/** A quick pick of a new date for a late reminder. */
data class DayChoice(@StringRes val labelRes: Int, val date: LocalDate)

/** Tomorrow, the coming Saturday and next week, without repeating a date. */
fun dayChoices(today: LocalDate): List<DayChoice> {
    val tomorrow = today.plusDays(1)
    val saturday = today.plusDays((DayOfWeek.SATURDAY.isoDayNumber - today.dayOfWeek.isoDayNumber + 6) % 7 + 1)
    val weekend = if (saturday == tomorrow) {
        DayChoice(R.string.reminder_chip_next_saturday, saturday.plusWeeks(1))
    } else {
        DayChoice(R.string.reminder_chip_saturday, saturday)
    }
    val choices = listOf(
        DayChoice(R.string.date_tomorrow, tomorrow),
        weekend,
        DayChoice(R.string.reminder_chip_next_week, today.plusWeeks(1)),
    )
    return choices.distinctBy { it.date }
}
