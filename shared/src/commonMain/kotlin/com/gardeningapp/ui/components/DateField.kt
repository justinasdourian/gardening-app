package com.gardeningapp.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.cancel
import com.gardeningapp.shared.resources.ok
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource

/**
 * A read-only text field showing a calendar date. Tapping it opens a date picker. [hint], if any, sits
 * under the field, such as how far the date is from today.
 */
@Composable
fun DateField(
    label: String,
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    earliestDate: LocalDate? = null,
    latestDate: LocalDate? = null,
) {
    var isPicking by rememberSaveable { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { if (it is PressInteraction.Release) isPicking = true }
    }
    Box(modifier = modifier) {
        LabeledTextField(
            value = date.toDisplayString(),
            onValueChange = {},
            label = label,
            readOnly = true,
            hint = hint,
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxWidth(),
        )
        if (isPicking) {
            PickDateDialog(
                initialDate = date,
                earliestDate = earliestDate,
                latestDate = latestDate,
                onPick = {
                    onDateChange(it)
                    isPicking = false
                },
                onDismiss = { isPicking = false },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PickDateDialog(
    initialDate: LocalDate,
    earliestDate: LocalDate?,
    latestDate: LocalDate?,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toUtcMillis(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcMillisToDate(utcTimeMillis).let {
                (earliestDate == null || it >= earliestDate) && (latestDate == null || it <= latestDate)
            }
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { state.selectedDateMillis?.let { onPick(utcMillisToDate(it)) } ?: onDismiss() }) {
                Text(stringResource(Res.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
        },
    ) {
        DatePicker(state = state)
    }
}

// Material's date picker works in UTC-midnight millis. Our dates have no zone, so convert at UTC.
private fun LocalDate.toUtcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()

private fun utcMillisToDate(millis: Long): LocalDate =
    Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date

@Preview
@Composable
private fun DateFieldPreview() {
    GardenTheme {
        DateField(
            label = "Planting date",
            date = LocalDate(2026, 12, 1),
            onDateChange = {},
            hint = "4 days ago",
        )
    }
}
