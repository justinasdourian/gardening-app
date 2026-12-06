package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.gardeningapp.R
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * How far [date] is from [today], in days: "4 days ago", "Yesterday", "Today", "Tomorrow" or "In 21 days".
 * Always days, never weeks or months, because gardeners count days to harvest.
 */
@Composable
fun relativeDay(date: LocalDate, today: LocalDate): String {
    val days = ChronoUnit.DAYS.between(today, date).toInt()
    return when {
        days < -1 -> pluralStringResource(R.plurals.date_days_ago, -days, -days)
        days == -1 -> stringResource(R.string.date_yesterday)
        days == 0 -> stringResource(R.string.date_today)
        days == 1 -> stringResource(R.string.date_tomorrow)
        else -> pluralStringResource(R.plurals.date_in_days, days, days)
    }
}
