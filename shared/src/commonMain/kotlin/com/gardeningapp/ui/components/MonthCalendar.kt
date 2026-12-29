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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.minusMonths
import com.gardeningapp.data.plusMonths
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_todo_day_none
import com.gardeningapp.shared.resources.a11y_todo_day_reminders
import com.gardeningapp.shared.resources.a11y_todo_day_today
import com.gardeningapp.shared.resources.a11y_todo_next_month
import com.gardeningapp.shared.resources.a11y_todo_previous_month
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.YearMonth
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.onDay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val DayHeight = 44.dp
private val TodayRing = 2.dp
private const val DAYS_IN_WEEK = 7
private const val LATER_ALPHA = 0.5f
private const val BRIEF_FROM_FONT_SCALE = 1.5f
private val MarkIconSize = 14.dp

/**
 * One month of days, with arrows to the others. Weeks start on the phone's first day. Days outside [earliest] to
 * [latest] can't be picked. With [marks], each day also shows what falls on it: the first crop's drawing and how many
 * more there are.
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
    marks: Map<LocalDate, List<CalendarMark>>? = null,
) {
    val locale = LocalLocale.current
    val firstDay = firstDayOfWeek(locale)
    Column(modifier = modifier.fillMaxWidth()) {
        MonthHeader(month, onMonthChange)
        Weekdays(firstDay, locale)
        val lead = (month.firstDay.dayOfWeek.isoDayNumber - firstDay.isoDayNumber + DAYS_IN_WEEK) % DAYS_IN_WEEK
        val cells = List(lead) { null } + (1..month.numberOfDays).map(month::onDay)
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
                                marks = marks?.let { it[day].orEmpty() },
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
        Arrow("‹", stringResource(Res.string.a11y_todo_previous_month)) { onMonthChange(month.minusMonths(1)) }
        Text(
            text = month.toTitle(LocalLocale.current),
            style = MaterialTheme.typography.titleMedium,
        )
        Arrow("›", stringResource(Res.string.a11y_todo_next_month)) { onMonthChange(month.plusMonths(1)) }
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
    // At large text the short names run together, so each day is its first letter, as in the date picker.
    val isBrief = LocalDensity.current.fontScale >= BRIEF_FROM_FONT_SCALE
    // Screen readers get the weekday from each day's own label.
    Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
        for (column in 0 until DAYS_IN_WEEK) {
            Text(
                text = DayOfWeek((firstDay.isoDayNumber - 1 + column) % DAYS_IN_WEEK + 1).toShortName(locale)
                    .let { if (isBrief) it.take(1) else it },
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
    marks: List<CalendarMark>?,
) {
    val colors = MaterialTheme.colorScheme
    val date = day.toDayDate(withYear = false)
    val named = if (isToday) stringResource(Res.string.a11y_todo_day_today, date) else date
    val description = when {
        marks == null -> named
        marks.isEmpty() -> stringResource(Res.string.a11y_todo_day_none, named)
        else -> pluralStringResource(Res.plurals.a11y_todo_day_reminders, marks.size, named, marks.size)
    }
    val shape = if (marks == null) CircleShape else MaterialTheme.shapes.medium
    val base = Modifier
        .heightIn(min = DayHeight)
        .fillMaxWidth()
        .background(if (isSelected) colors.primary else Color.Transparent, shape)
        .border(TodayRing, if (isToday && !isSelected) GardenTheme.colors.noticeIcon else Color.Transparent, shape)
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
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = day.day.toString(),
                modifier = Modifier.padding(vertical = if (marks == null) Spacing.ExtraSmall else 0.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = when {
                    isSelected -> colors.onPrimary
                    isEnabled -> colors.onSurface
                    else -> colors.outline
                },
            )
            if (marks != null) Marks(marks, isSelected)
        }
    }
}

/** Keeps its height on a day with nothing, so the weeks stay even. */
@Composable
private fun Marks(marks: List<CalendarMark>, isSelected: Boolean) {
    val colors = MaterialTheme.colorScheme
    // The drawing plus the "+n" line at the current text size, so every week is as tall as the fullest.
    val countHeight = with(LocalDensity.current) { MaterialTheme.typography.labelMedium.lineHeight.toDp() }
    Column(
        modifier = Modifier.heightIn(min = MarkIconSize + countHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val first = marks.firstOrNull() ?: return@Column
        CropIcon(
            cropName = first.cropName,
            variety = first.variety,
            isPlanned = first.isPlanned,
            size = MarkIconSize,
            modifier = Modifier.alpha(if (first.isLater) LATER_ALPHA else 1f),
        )
        if (marks.size > 1) {
            Text(
                text = "+${marks.size - 1}",
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) colors.onPrimary else colors.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MonthCalendarPreview() {
    GardenTheme {
        MonthCalendar(
            month = YearMonth(2026, 7),
            selected = LocalDate(2026, 7, 10),
            today = LocalDate(2026, 7, 6),
            onPick = {},
            onMonthChange = {},
            earliest = LocalDate(2026, 7, 6),
        )
    }
}
