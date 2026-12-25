package com.gardeningapp.ui.harvests

import androidx.compose.runtime.Composable
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.date_days_ago
import com.gardeningapp.shared.resources.date_range
import com.gardeningapp.shared.resources.date_today_inline
import com.gardeningapp.shared.resources.date_yesterday_inline
import com.gardeningapp.shared.resources.harvest_weeks
import com.gardeningapp.shared.resources.history_days
import com.gardeningapp.ui.components.toDisplayString
import com.gardeningapp.ui.components.toShortDate
import com.gardeningapp.ui.components.toWholeNumber
import kotlin.math.roundToInt
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val DAYS_IN_WEEK = 7
private const val WEEKS_FROM_DAYS = 14

/** How long a harvest lasted: days under two weeks, then weeks rounded to the nearest, or null when under a day. */
@Composable
fun harvestLength(days: Int): String? = when {
    days < 1 -> null

    days < WEEKS_FROM_DAYS -> pluralStringResource(Res.plurals.history_days, days, days.toWholeNumber())

    else -> {
        val weeks = (days / DAYS_IN_WEEK.toFloat()).roundToInt()
        pluralStringResource(Res.plurals.harvest_weeks, weeks, weeks)
    }
}

/**
 * "Jul 14 – Oct 4, 2025", with the first year too when they differ. Only [end] when [start] isn't before it: saved data
 * may have a planting cleared before the day she tapped Start harvest.
 */
@Composable
fun harvestSpan(start: LocalDate, end: LocalDate): String = when {
    start >= end -> end.toDisplayString()

    else -> stringResource(
        Res.string.date_range,
        start.toShortDate(withYear = start.year != end.year),
        end.toShortDate(withYear = true),
    )
}

/** When she last picked, as it reads inside a line: "today", "yesterday" or "2 days ago". */
@Composable
fun lastHarvestDay(date: LocalDate, today: LocalDate): String {
    val days = date.daysUntil(today)
    return when {
        days <= 0 -> stringResource(Res.string.date_today_inline)
        days == 1 -> stringResource(Res.string.date_yesterday_inline)
        else -> pluralStringResource(Res.plurals.date_days_ago, days, days.toWholeNumber())
    }
}
