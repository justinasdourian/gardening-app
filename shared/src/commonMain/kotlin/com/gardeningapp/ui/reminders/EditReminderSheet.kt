package com.gardeningapp.ui.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderSource
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.plusDays
import com.gardeningapp.data.takeCodePoints
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.details_cancel_plan
import com.gardeningapp.shared.resources.packet_form_days_to_maturity
import com.gardeningapp.shared.resources.reminder_add
import com.gardeningapp.shared.resources.reminder_around
import com.gardeningapp.shared.resources.reminder_delete
import com.gardeningapp.shared.resources.reminder_field_name
import com.gardeningapp.shared.resources.reminder_from_packet
import com.gardeningapp.shared.resources.reminder_label_days_after_planting
import com.gardeningapp.shared.resources.reminder_label_days_after_sowing
import com.gardeningapp.shared.resources.reminder_last_done
import com.gardeningapp.shared.resources.reminder_mark_done
import com.gardeningapp.shared.resources.reminder_mark_planted
import com.gardeningapp.shared.resources.reminder_mode_after
import com.gardeningapp.shared.resources.reminder_mode_date
import com.gardeningapp.shared.resources.reminder_no_date_yet
import com.gardeningapp.shared.resources.reminder_remind_me
import com.gardeningapp.shared.resources.reminder_save
import com.gardeningapp.shared.resources.reminder_skip
import com.gardeningapp.shared.resources.reminder_start_harvest
import com.gardeningapp.shared.resources.reminder_use_packet
import com.gardeningapp.shared.resources.reminder_use_usual
import com.gardeningapp.shared.resources.reminder_usual_timing
import com.gardeningapp.shared.resources.suggestion_source
import com.gardeningapp.shared.resources.suggestion_use
import com.gardeningapp.ui.components.DateChip
import com.gardeningapp.ui.components.DaysStepper
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.components.MonthCalendar
import com.gardeningapp.ui.components.ReminderSheetFrame
import com.gardeningapp.ui.components.SwitchRow
import com.gardeningapp.ui.components.outdentTextButton
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.daysUntil
import org.jetbrains.compose.resources.stringResource

/** Adds or edits one reminder. [subtitle] names the planting and its bed. */
@Composable
fun EditReminderSheet(
    form: EditReminderForm,
    subtitle: String,
    callbacks: ReminderCallbacks,
    message: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    // A half typed number in either stepper holds Save off.
    var areDaysValid by remember { mutableStateOf(true) }
    var isIntervalValid by remember { mutableStateOf(true) }
    ReminderSheetFrame(
        title = form.original?.let { reminderTitle(it) }
            ?: if (form.type == ReminderType.Custom && !form.isNaming) {
                form.title
            } else {
                stringResource(form.type.labelRes)
            },
        subtitle = subtitle,
        onDismiss = callbacks.onDismiss,
        message = message,
        modifier = modifier,
        footer = { SaveButton(form, areDaysValid && isIntervalValid, callbacks.onSave) },
    ) {
        EditFields(form, callbacks) { areDaysValid = it }
        More(form, callbacks) { isIntervalValid = it }
    }
}

@Composable
private fun SaveButton(form: EditReminderForm, isTypingValid: Boolean, onSave: () -> Unit) {
    Button(
        onClick = onSave,
        enabled = form.canSave && isTypingValid,
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.Medium),
    ) {
        Text(stringResource(if (form.original == null) Res.string.reminder_add else Res.string.reminder_save))
    }
}

@Composable
private fun ColumnScope.EditFields(
    form: EditReminderForm,
    callbacks: ReminderCallbacks,
    onDaysValidChange: (Boolean) -> Unit,
) {
    val change = callbacks.onFormChange
    if (form.isNaming) {
        LabeledTextField(
            value = form.title,
            onValueChange = { text ->
                change { it.copy(title = text.takeCodePoints(ReminderRepository.MAX_TITLE_LENGTH)) }
            },
            label = stringResource(Res.string.reminder_field_name),
            modifier = Modifier.fillMaxWidth(),
        )
        if (!form.isRelative) {
            Choices(
                first = stringResource(Res.string.reminder_mode_after),
                second = stringResource(Res.string.reminder_mode_date),
                isSecond = form.isFixedDate,
                onPick = { isDate -> change { it.withMode(isDate) } },
            )
        }
    }
    Timing(form, change)
    Choices(form, change)
    if (form.isCounted) Counted(form, change, onDaysValidChange)
    if (form.hasCalendar) {
        MonthCalendar(
            month = form.month,
            selected = form.due,
            today = form.today,
            onPick = { date -> change { it.withDue(date) } },
            onMonthChange = { month -> change { it.copy(month = month) } },
            earliest = form.earliestDate,
        )
    }
}

/** The date or timing as it stands, where it came from, and how long it took last time. */
@Composable
private fun Timing(form: EditReminderForm, change: ((EditReminderForm) -> EditReminderForm) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
        val due = form.due
        Text(
            text = when {
                due == null -> stringResource(Res.string.reminder_no_date_yet)

                form.isRelative -> daysAfterPlanting(form.days ?: 0, form.sowing)

                form.type == ReminderType.Harvest ->
                    stringResource(Res.string.reminder_around, dayDate(due, form.today))

                else -> dayDate(due, form.today)
            },
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        val starting = form.startingDays
        if (starting != null) Source(form, starting, change)
        form.lastTime?.let { LastTimeLine(form.type, it) }
    }
}

/** Says where the days came from, or offers to go back to them. */
@Composable
private fun Source(
    form: EditReminderForm,
    startingDays: Int,
    change: ((EditReminderForm) -> EditReminderForm) -> Unit,
) {
    val source = form.startingSource
    val zone = form.suggestedZone
    // Timing from a suggestion for something the planting no longer is has no source to name.
    if (source == ReminderSource.Suggested && zone == null) return
    if (form.isAt(startingDays)) {
        val line = when (source) {
            ReminderSource.Packet -> stringResource(Res.string.reminder_from_packet)
            ReminderSource.Suggested -> stringResource(Res.string.suggestion_source, requireNotNull(zone))
            else -> stringResource(Res.string.reminder_usual_timing)
        }
        Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        val label = when (source) {
            ReminderSource.Packet -> Res.string.reminder_use_packet
            ReminderSource.Suggested -> Res.string.suggestion_use
            else -> Res.string.reminder_use_usual
        }
        TextButton(onClick = { change { it.withDue(it.plantedDate.plusDays(startingDays)) } }) {
            Text(stringResource(label))
        }
    }
}

/** Quick new dates for a late reminder. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Choices(form: EditReminderForm, change: ((EditReminderForm) -> EditReminderForm) -> Unit) {
    val choices = form.choices
    if (choices.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        choices.forEach { choice ->
            DateChip(
                label = stringResource(choice.labelRes),
                isSelected = form.due == choice.date,
                onClick = { change { it.withDue(choice.date) } },
            )
        }
    }
}

@Composable
private fun Counted(
    form: EditReminderForm,
    change: ((EditReminderForm) -> EditReminderForm) -> Unit,
    onValidChange: (Boolean) -> Unit,
) {
    val label = when {
        form.type == ReminderType.Harvest -> Res.string.packet_form_days_to_maturity
        form.sowing == Sowing.Sown -> Res.string.reminder_label_days_after_sowing
        else -> Res.string.reminder_label_days_after_planting
    }
    DaysStepper(
        label = stringResource(label),
        days = form.due?.let { form.plantedDate.daysUntil(it) },
        onLess = { change { it.withFewerDays() } },
        onMore = { change { it.withMoreDays() } },
        onType = { days -> change { it.withDays(days) } },
        min = form.plantedDate.daysUntil(form.earliestDate),
        onValidChange = onValidChange,
    )
}

/** Remind me or Repeat, when it was last done, and what else she can do with it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun More(form: EditReminderForm, callbacks: ReminderCallbacks, onIntervalValidChange: (Boolean) -> Unit) {
    if (form.type == ReminderType.Harvest) {
        SwitchRow(
            label = stringResource(Res.string.reminder_remind_me),
            isOn = form.isReminding,
            onChange = { isOn -> callbacks.onFormChange { it.copy(isReminding = isOn) } },
        )
    }
    if (form.canRepeat) RepeatFields(form, callbacks.onFormChange, onValidChange = onIntervalValidChange)
    val reminder = form.original ?: return
    reminder.lastDoneDate?.let {
        LineButton(
            label = stringResource(Res.string.reminder_last_done),
            value = dayDate(it, form.today),
            onClick = { callbacks.onLastDoneClick(reminder.id) },
        )
    }
    // All text buttons, so none reads as already selected, and the first one's label lines up with the sheet.
    FlowRow(Modifier.outdentTextButton(), horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        if (form.canFinish) {
            TextButton(onClick = { callbacks.onFinish(reminder.id) }) {
                Text(stringResource(finishLabel(form)))
            }
        }
        if (form.canSkip) TextButton(onClick = callbacks.onSkip) { Text(stringResource(Res.string.reminder_skip)) }
        if (form.canDelete) Delete(form, callbacks)
    }
}

@Composable
private fun Delete(form: EditReminderForm, callbacks: ReminderCallbacks) {
    val isPlan = form.type == ReminderType.Plant
    TextButton(
        onClick = { if (isPlan) callbacks.onCancelPlanClick(form.plantingId) else callbacks.onDeleteClick() },
    ) {
        Text(
            text = stringResource(if (isPlan) Res.string.details_cancel_plan else Res.string.reminder_delete),
            // Delete turns red in its confirm dialog. Canceling a plan is red here.
            color = if (isPlan) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun finishLabel(form: EditReminderForm) = when (form.type) {
    ReminderType.Plant -> Res.string.reminder_mark_planted
    ReminderType.Harvest -> Res.string.reminder_start_harvest
    else -> Res.string.reminder_mark_done
}
