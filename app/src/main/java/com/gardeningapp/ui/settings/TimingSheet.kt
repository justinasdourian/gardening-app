package com.gardeningapp.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.gardeningapp.R
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderType
import com.gardeningapp.ui.components.DaysStepper
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.components.ReminderSheetFrame
import com.gardeningapp.ui.components.SwitchRow
import com.gardeningapp.ui.reminders.labelRes
import com.gardeningapp.ui.theme.Spacing

/** The sheet for a usual timing or one of her own reminders. */
@Composable
internal fun TimingSheet(form: TimingForm, callbacks: SettingsCallbacks, modifier: Modifier = Modifier) {
    val isCustom = form.type == ReminderType.Custom
    var areDaysValid by remember { mutableStateOf(true) }
    var isIntervalValid by remember { mutableStateOf(true) }
    ReminderSheetFrame(
        title = stringResource(if (isCustom) R.string.settings_custom_title else form.type.labelRes),
        subtitle = stringResource(if (isCustom) R.string.settings_custom_note else R.string.settings_usual_note),
        onDismiss = callbacks.onCloseSheet,
        message = {},
        modifier = modifier,
        footer = { Footer(form, areDaysValid && isIntervalValid, callbacks) },
    ) {
        if (isCustom) {
            LabeledTextField(
                value = form.title,
                onValueChange = { text -> callbacks.onChange { it.withTitle(text) } },
                label = stringResource(R.string.reminder_field_name),
            )
        }
        DaysStepper(
            label = stringResource(daysLabel(form.type)),
            days = form.days,
            onLess = { callbacks.onChange { it.withDays(it.days - 1) } },
            onMore = { callbacks.onChange { it.withDays(it.days + 1) } },
            onType = { days -> callbacks.onChange { it.withDays(days) } },
            min = form.minDays,
            onValidChange = { areDaysValid = it },
        )
        if (form.canRepeat) Repeat(form, callbacks) { isIntervalValid = it }
    }
}

@Composable
private fun ColumnScope.Repeat(form: TimingForm, callbacks: SettingsCallbacks, onValidChange: (Boolean) -> Unit) {
    SwitchRow(
        label = stringResource(R.string.reminder_repeat),
        isOn = form.isRepeating,
        onChange = { isOn -> callbacks.onChange { it.copy(isRepeating = isOn) } },
    )
    if (!form.isRepeating) return
    DaysStepper(
        label = stringResource(R.string.reminder_repeat_every),
        days = form.everyDays,
        onLess = { callbacks.onChange { it.withEveryDays(it.everyDays - 1) } },
        onMore = { callbacks.onChange { it.withEveryDays(it.everyDays + 1) } },
        onType = { days -> callbacks.onChange { it.withEveryDays(days) } },
        unit = pluralStringResource(R.plurals.reminder_repeat_unit, form.everyDays),
        min = ReminderRepository.EVERY_DAYS.first,
        onValidChange = onValidChange,
    )
}

@Composable
private fun Footer(form: TimingForm, isTypingValid: Boolean, callbacks: SettingsCallbacks) {
    Column(Modifier.padding(top = Spacing.Medium), verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Button(
            onClick = callbacks.onSave,
            enabled = form.canSave && isTypingValid,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.reminder_save))
        }
        if (form.savedId != null) {
            TextButton(onClick = callbacks.onAskDelete) {
                Text(stringResource(R.string.reminder_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private fun daysLabel(type: ReminderType): Int = when (type) {
    ReminderType.Plant -> R.string.settings_label_days_before_planting
    ReminderType.Harvest -> R.string.settings_label_days_before_harvest
    ReminderType.Thin -> R.string.reminder_label_days_after_sowing
    ReminderType.Fertilize, ReminderType.Custom -> R.string.reminder_label_days_after_planting
}
