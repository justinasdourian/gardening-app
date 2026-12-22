package com.gardeningapp.ui.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.gardeningapp.R
import com.gardeningapp.ui.components.DaysStepper
import com.gardeningapp.ui.components.MonthCalendar
import com.gardeningapp.ui.theme.Spacing

/** The Repeat line, which opens to the switch, the interval and when it stops. */
@Composable
fun RepeatFields(
    form: EditReminderForm,
    onChange: ((EditReminderForm) -> EditReminderForm) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        val value = if (form.isRepeating) everyText(form.everyDays) else stringResource(R.string.reminder_repeat_never)
        LineButton(
            label = stringResource(R.string.reminder_repeat),
            value = value,
            onClick = { onChange { it.copy(isRepeatOpen = !it.isRepeatOpen) } },
            modifier = Modifier.semantics { stateDescription = value },
        )
        if (form.isRepeatOpen) {
            SwitchRow(
                label = stringResource(R.string.reminder_repeat_this),
                isOn = form.isRepeating,
                onChange = { isOn -> onChange { it.withRepeating(isOn) } },
            )
            if (form.isRepeating) Interval(form, onChange)
        }
    }
}

@Composable
private fun ColumnScope.Interval(form: EditReminderForm, onChange: ((EditReminderForm) -> EditReminderForm) -> Unit) {
    DaysStepper(
        label = stringResource(R.string.reminder_repeat_every),
        days = form.everyDays,
        onLess = { onChange { it.withEveryDays(it.everyDays - 1) } },
        onMore = { onChange { it.withEveryDays(it.everyDays + 1) } },
        onType = { days -> onChange { it.withEveryDays(days) } },
        unit = pluralStringResource(R.plurals.reminder_repeat_unit, form.everyDays),
    )
    Text(stringResource(R.string.reminder_until), style = MaterialTheme.typography.labelMedium)
    Choices(
        first = stringResource(R.string.reminder_until_out),
        second = stringResource(R.string.reminder_until_date),
        isSecond = form.isUntilDate,
        onPick = { isDate -> onChange { it.withUntilDate(isDate) } },
    )
    val until = form.untilDate
    if (form.isUntilDate && until != null) {
        Text(dayDate(until, form.today), style = MaterialTheme.typography.titleMedium)
        MonthCalendar(
            month = form.untilMonth,
            selected = until,
            today = form.today,
            onPick = { date -> onChange { it.copy(untilDate = date) } },
            onMonthChange = { month -> onChange { it.copy(untilMonth = month) } },
            earliest = (form.due ?: form.today).plusDays(1),
        )
    }
}

/** Two choices side by side. */
@Composable
fun Choices(
    first: String,
    second: String,
    isSecond: Boolean,
    onPick: (isSecond: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        listOf(first, second).forEachIndexed { index, label ->
            SegmentedButton(
                selected = isSecond == (index == 1),
                onClick = { onPick(index == 1) },
                shape = SegmentedButtonDefaults.itemShape(index, 2),
                label = { Text(label) },
            )
        }
    }
}
