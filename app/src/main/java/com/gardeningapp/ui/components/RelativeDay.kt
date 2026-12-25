package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.date_days_ago
import com.gardeningapp.shared.resources.date_in_days
import com.gardeningapp.shared.resources.date_today
import com.gardeningapp.shared.resources.date_tomorrow
import com.gardeningapp.shared.resources.date_yesterday
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * How far [date] is from [today], in days: "4 days ago", "Yesterday", "Today", "Tomorrow" or "In 21 days".
 * Always days, never weeks or months, because gardeners count days to harvest.
 */
@Composable
fun relativeDay(date: LocalDate, today: LocalDate): String {
    val days = today.daysUntil(date)
    return when {
        days < -1 -> pluralStringResource(Res.plurals.date_days_ago, -days, (-days).toWholeNumber())
        days == -1 -> stringResource(Res.string.date_yesterday)
        days == 0 -> stringResource(Res.string.date_today)
        days == 1 -> stringResource(Res.string.date_tomorrow)
        else -> pluralStringResource(Res.plurals.date_in_days, days, days.toWholeNumber())
    }
}
