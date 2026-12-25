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
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_delete
import com.gardeningapp.shared.resources.reminder_field_name
import com.gardeningapp.shared.resources.reminder_label_days_after_planting
import com.gardeningapp.shared.resources.reminder_label_days_after_sowing
import com.gardeningapp.shared.resources.reminder_repeat
import com.gardeningapp.shared.resources.reminder_repeat_every
import com.gardeningapp.shared.resources.reminder_repeat_unit
import com.gardeningapp.shared.resources.reminder_save
import com.gardeningapp.shared.resources.settings_custom_note
import com.gardeningapp.shared.resources.settings_custom_title
import com.gardeningapp.shared.resources.settings_label_days_before_harvest
import com.gardeningapp.shared.resources.settings_label_days_before_planting
import com.gardeningapp.shared.resources.settings_usual_note
import com.gardeningapp.ui.components.DaysStepper
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.components.ReminderSheetFrame
import com.gardeningapp.ui.components.SwitchRow
import com.gardeningapp.ui.reminders.labelRes
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The sheet for a usual timing or one of her own reminders. */
@Composable
internal fun TimingSheet(form: TimingForm, callbacks: SettingsCallbacks, modifier: Modifier = Modifier) {
    val isCustom = form.type == ReminderType.Custom
    var areDaysValid by remember { mutableStateOf(true) }
    var isIntervalValid by remember { mutableStateOf(true) }
    ReminderSheetFrame(
        title = stringResource(if (isCustom) Res.string.settings_custom_title else form.type.labelRes),
        subtitle = stringResource(if (isCustom) Res.string.settings_custom_note else Res.string.settings_usual_note),
        onDismiss = callbacks.onCloseSheet,
        message = {},
        modifier = modifier,
        footer = { Footer(form, areDaysValid && isIntervalValid, callbacks) },
    ) {
        if (isCustom) {
            LabeledTextField(
                value = form.title,
                onValueChange = { text -> callbacks.onChange { it.withTitle(text) } },
                label = stringResource(Res.string.reminder_field_name),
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
        label = stringResource(Res.string.reminder_repeat),
        isOn = form.isRepeating,
        onChange = { isOn -> callbacks.onChange { it.copy(isRepeating = isOn) } },
    )
    if (!form.isRepeating) return
    DaysStepper(
        label = stringResource(Res.string.reminder_repeat_every),
        days = form.everyDays,
        onLess = { callbacks.onChange { it.withEveryDays(it.everyDays - 1) } },
        onMore = { callbacks.onChange { it.withEveryDays(it.everyDays + 1) } },
        onType = { days -> callbacks.onChange { it.withEveryDays(days) } },
        unit = pluralStringResource(Res.plurals.reminder_repeat_unit, form.everyDays),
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
            Text(stringResource(Res.string.reminder_save))
        }
        if (form.savedId != null) {
            TextButton(onClick = callbacks.onAskDelete) {
                Text(stringResource(Res.string.reminder_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

private fun daysLabel(type: ReminderType): StringResource = when (type) {
    ReminderType.Plant -> Res.string.settings_label_days_before_planting
    ReminderType.Harvest -> Res.string.settings_label_days_before_harvest
    ReminderType.Thin -> Res.string.reminder_label_days_after_sowing
    ReminderType.Fertilize, ReminderType.Custom -> Res.string.reminder_label_days_after_planting
}
