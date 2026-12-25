package com.gardeningapp.ui.reminders

import com.gardeningapp.data.plusDays
import com.gardeningapp.data.plusWeeks
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.date_tomorrow
import com.gardeningapp.shared.resources.reminder_chip_next_saturday
import com.gardeningapp.shared.resources.reminder_chip_next_week
import com.gardeningapp.shared.resources.reminder_chip_saturday
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.StringResource

/** A quick pick of a new date for a late reminder. */
data class DayChoice(val labelRes: StringResource, val date: LocalDate)

/** Tomorrow, the coming Saturday and next week, without repeating a date. */
fun dayChoices(today: LocalDate): List<DayChoice> {
    val tomorrow = today.plusDays(1)
    val saturday = today.plusDays((DayOfWeek.SATURDAY.isoDayNumber - today.dayOfWeek.isoDayNumber + 6) % 7 + 1)
    val weekend = if (saturday == tomorrow) {
        DayChoice(Res.string.reminder_chip_next_saturday, saturday.plusWeeks(1))
    } else {
        DayChoice(Res.string.reminder_chip_saturday, saturday)
    }
    val choices = listOf(
        DayChoice(Res.string.date_tomorrow, tomorrow),
        weekend,
        DayChoice(Res.string.reminder_chip_next_week, today.plusWeeks(1)),
    )
    return choices.distinctBy { it.date }
}
