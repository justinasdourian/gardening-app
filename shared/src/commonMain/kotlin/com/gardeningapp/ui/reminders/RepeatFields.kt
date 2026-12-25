package com.gardeningapp.ui.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.plusDays
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_repeat
import com.gardeningapp.shared.resources.reminder_repeat_every
import com.gardeningapp.shared.resources.reminder_repeat_never
import com.gardeningapp.shared.resources.reminder_repeat_this
import com.gardeningapp.shared.resources.reminder_repeat_unit
import com.gardeningapp.shared.resources.reminder_until
import com.gardeningapp.shared.resources.reminder_until_date
import com.gardeningapp.shared.resources.reminder_until_out
import com.gardeningapp.ui.components.ChevronDown
import com.gardeningapp.ui.components.ChevronUp
import com.gardeningapp.ui.components.DaysStepper
import com.gardeningapp.ui.components.MonthCalendar
import com.gardeningapp.ui.components.SwitchRow
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The Repeat line, which opens to the switch, the interval and when it stops. */
@Composable
fun RepeatFields(
    form: EditReminderForm,
    onChange: ((EditReminderForm) -> EditReminderForm) -> Unit,
    modifier: Modifier = Modifier,
    onValidChange: (Boolean) -> Unit = {},
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        val value = if (form.isRepeating) {
            everyText(
                form.everyDays,
            )
        } else {
            stringResource(Res.string.reminder_repeat_never)
        }
        val toggle = { onChange { it.copy(isRepeatOpen = !it.isRepeatOpen) } }
        LineButton(
            label = stringResource(Res.string.reminder_repeat),
            value = value,
            onClick = toggle,
            modifier = Modifier.semantics {
                if (form.isRepeatOpen) {
                    collapse {
                        toggle()
                        true
                    }
                } else {
                    expand {
                        toggle()
                        true
                    }
                }
            },
            icon = if (form.isRepeatOpen) ChevronUp else ChevronDown,
        )
        if (form.isRepeatOpen) {
            SwitchRow(
                label = stringResource(Res.string.reminder_repeat_this),
                isOn = form.isRepeating,
                onChange = { isOn -> onChange { it.withRepeating(isOn) } },
            )
            if (form.isRepeating) Interval(form, onChange, onValidChange)
        }
    }
}

@Composable
private fun ColumnScope.Interval(
    form: EditReminderForm,
    onChange: ((EditReminderForm) -> EditReminderForm) -> Unit,
    onValidChange: (Boolean) -> Unit,
) {
    DaysStepper(
        label = stringResource(Res.string.reminder_repeat_every),
        days = form.everyDays,
        onLess = { onChange { it.withEveryDays(it.everyDays - 1) } },
        onMore = { onChange { it.withEveryDays(it.everyDays + 1) } },
        onType = { days -> onChange { it.withEveryDays(days) } },
        unit = pluralStringResource(Res.plurals.reminder_repeat_unit, form.everyDays),
        min = ReminderRepository.EVERY_DAYS.first,
        onValidChange = onValidChange,
    )
    Text(stringResource(Res.string.reminder_until), style = MaterialTheme.typography.labelMedium)
    Choices(
        first = stringResource(Res.string.reminder_until_out),
        second = stringResource(Res.string.reminder_until_date),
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
                label = { Text(label, maxLines = 1) },
                // No checkmark: with it, both long labels wrap at large text.
                icon = {},
                contentPadding = PaddingValues(horizontal = Spacing.ExtraSmall),
            )
        }
    }
}
