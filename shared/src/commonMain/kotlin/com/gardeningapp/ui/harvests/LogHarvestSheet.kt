package com.gardeningapp.ui.harvests

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.Planting
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.details_clear
import com.gardeningapp.shared.resources.form_save
import com.gardeningapp.shared.resources.harvest_clear_note
import com.gardeningapp.shared.resources.harvest_delete
import com.gardeningapp.shared.resources.harvest_details
import com.gardeningapp.shared.resources.harvest_details_placeholder
import com.gardeningapp.shared.resources.harvest_edit
import com.gardeningapp.shared.resources.harvest_log
import com.gardeningapp.shared.resources.harvest_save_and_clear
import com.gardeningapp.shared.resources.harvest_when
import com.gardeningapp.shared.resources.todo_row_place
import com.gardeningapp.ui.components.DateField
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.components.ReminderSheetFrame
import com.gardeningapp.ui.components.SwitchRow
import com.gardeningapp.ui.components.outdentTextButton
import com.gardeningapp.ui.components.relativeDay
import com.gardeningapp.ui.planting.displayName
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private const val DETAILS_MIN_LINES = 2

/** Logs a picking, or edits one: the day, her words, and for a new one the switch that clears the planting too. */
@Composable
fun LogHarvestSheet(
    form: HarvestForm,
    planting: Planting,
    bedName: String,
    harvests: List<Harvest>,
    today: LocalDate,
    callbacks: HarvestCallbacks,
    message: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isClearing = form.willClear(planting, harvests)
    ReminderSheetFrame(
        title = stringResource(if (form.isEditing) Res.string.harvest_edit else Res.string.harvest_log),
        subtitle = stringResource(Res.string.todo_row_place, planting.displayName, bedName),
        onDismiss = callbacks.onDismiss,
        message = message,
        modifier = modifier,
        footer = { SaveButton(form.isSaving, isClearing, callbacks.onSave) },
    ) {
        DateField(
            label = stringResource(Res.string.harvest_when),
            date = form.date,
            onDateChange = callbacks.onDateChange,
            modifier = Modifier.fillMaxWidth(),
            hint = relativeDay(form.date, today),
            earliestDate = planting.plantedDate,
            latestDate = planting.removedDate ?: today,
        )
        LabeledTextField(
            value = form.details,
            onValueChange = callbacks.onDetailsChange,
            label = stringResource(Res.string.harvest_details),
            placeholder = stringResource(Res.string.harvest_details_placeholder),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = DETAILS_MIN_LINES),
        )
        if (form.offersClear(planting, harvests)) ClearSwitch(isClearing, callbacks.onClearingChange)
        if (form.isEditing) {
            TextButton(onClick = callbacks.onDeleteClick, modifier = Modifier.outdentTextButton()) {
                Text(stringResource(Res.string.harvest_delete), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/** The switch, with its note scrolled into view once it is on. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClearSwitch(isOn: Boolean, onChange: (Boolean) -> Unit) {
    val requester = remember { BringIntoViewRequester() }
    Column(Modifier.bringIntoViewRequester(requester)) {
        SwitchRow(label = stringResource(Res.string.details_clear), isOn = isOn, onChange = onChange)
        if (isOn) {
            Text(
                text = stringResource(Res.string.harvest_clear_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    LaunchedEffect(isOn) {
        if (!isOn) return@LaunchedEffect
        // Once the note has been laid out.
        withFrameNanos {}
        requester.bringIntoView()
    }
}

@Composable
private fun SaveButton(isSaving: Boolean, isClearing: Boolean, onClick: () -> Unit) {
    val colors = if (isClearing) {
        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
    } else {
        ButtonDefaults.buttonColors()
    }
    Button(
        onClick = onClick,
        enabled = !isSaving,
        colors = colors,
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.Medium),
    ) {
        Text(stringResource(if (isClearing) Res.string.harvest_save_and_clear else Res.string.form_save))
    }
}
