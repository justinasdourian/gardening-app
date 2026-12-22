package com.gardeningapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

private val DayHeight = 44.dp
private val TodayRing = 2.dp
private const val DAYS_IN_WEEK = 7

/**
 * One month of days, with arrows to the others. Weeks start on the phone's first day. Days outside [earliest] to
 * [latest] can't be picked.
 */
@Composable
fun MonthCalendar(
    month: YearMonth,
    selected: LocalDate?,
    today: LocalDate,
    onPick: (LocalDate) -> Unit,
    onMonthChange: (YearMonth) -> Unit,
    modifier: Modifier = Modifier,
    earliest: LocalDate? = null,
    latest: LocalDate? = null,
) {
    val locale = LocalLocale.current.platformLocale
    val firstDay = WeekFields.of(locale).firstDayOfWeek
    Column(modifier = modifier.fillMaxWidth()) {
        MonthHeader(month, onMonthChange)
        Weekdays(firstDay, locale)
        val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + DAYS_IN_WEEK) % DAYS_IN_WEEK
        val cells = List(lead) { null } + (1..month.lengthOfMonth()).map(month::atDay)
        cells.chunked(DAYS_IN_WEEK).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                for (column in 0 until DAYS_IN_WEEK) {
                    val day = week.getOrNull(column)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (day != null) {
                            Day(
                                day = day,
                                isSelected = day == selected,
                                isToday = day == today,
                                isEnabled = (earliest == null || day >= earliest) && (latest == null || day <= latest),
                                onPick = onPick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(month: YearMonth, onMonthChange: (YearMonth) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Arrow("‹", stringResource(R.string.a11y_todo_previous_month)) { onMonthChange(month.minusMonths(1)) }
        Text(
            text = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", LocalLocale.current.platformLocale)),
            style = MaterialTheme.typography.titleMedium,
        )
        Arrow("›", stringResource(R.string.a11y_todo_next_month)) { onMonthChange(month.plusMonths(1)) }
    }
}

@Composable
private fun Arrow(symbol: String, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.semantics { contentDescription = description }) {
        Text(symbol, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun Weekdays(firstDay: DayOfWeek, locale: Locale) {
    // Screen readers get the weekday from each day's own label.
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
        for (column in 0 until DAYS_IN_WEEK) {
            Text(
                text = firstDay.plus(column.toLong()).getDisplayName(TextStyle.SHORT, locale),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun Day(
    day: LocalDate,
    isSelected: Boolean,
    isToday: Boolean,
    isEnabled: Boolean,
    onPick: (LocalDate) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val date = day.toDayDate(withYear = false)
    val description = if (isToday) stringResource(R.string.a11y_todo_day_today, date) else date
    val base = Modifier
        .heightIn(min = DayHeight)
        .fillMaxWidth()
        .background(if (isSelected) colors.primary else Color.Transparent, CircleShape)
        .border(TodayRing, if (isToday && !isSelected) colors.secondary else Color.Transparent, CircleShape)
    Box(
        modifier = base.clickable(enabled = isEnabled) { onPick(day) }.clearAndSetSemantics {
            contentDescription = description
            selected = isSelected
            if (isEnabled) {
                onClick {
                    onPick(day)
                    true
                }
            } else {
                disabled()
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = day.dayOfMonth.toString(),
            modifier = Modifier.padding(vertical = Spacing.ExtraSmall),
            style = MaterialTheme.typography.bodyLarge,
            color = when {
                isSelected -> colors.onPrimary
                isEnabled -> colors.onSurface
                else -> colors.outline
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MonthCalendarPreview() {
    GardenTheme {
        MonthCalendar(
            month = YearMonth.of(2026, 7),
            selected = LocalDate.of(2026, 7, 10),
            today = LocalDate.of(2026, 7, 6),
            onPick = {},
            onMonthChange = {},
            earliest = LocalDate.of(2026, 7, 6),
        )
    }
}
