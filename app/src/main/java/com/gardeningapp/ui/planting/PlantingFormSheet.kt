package com.gardeningapp.ui.planting

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.ui.components.DateField
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.LocalDate

private val StepperHeight = 56.dp
private val StepperValueWidth = 32.dp
private val StepperBorderWidth = 1.dp

/** Plants an empty square, or edits a planting when [PlantingForm.isEditing]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantingFormSheet(
    form: PlantingForm,
    today: LocalDate,
    onCropNameChange: (String) -> Unit,
    onVarietyChange: (String) -> Unit,
    onPlantCountChange: (Int) -> Unit,
    onPlantedDateChange: (LocalDate) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        // Fully expanded only: a half-open form would hide the Save button.
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        PlantingFormContent(
            form = form,
            today = today,
            onCropNameChange = onCropNameChange,
            onVarietyChange = onVarietyChange,
            onPlantCountChange = onPlantCountChange,
            onPlantedDateChange = onPlantedDateChange,
            onCancel = onCancel,
            onSave = onSave,
        )
    }
}

@Composable
private fun PlantingFormContent(
    form: PlantingForm,
    today: LocalDate,
    onCropNameChange: (String) -> Unit,
    onVarietyChange: (String) -> Unit,
    onPlantCountChange: (Int) -> Unit,
    onPlantedDateChange: (LocalDate) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.ExtraLarge, end = Spacing.ExtraLarge, bottom = Spacing.ExtraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
    ) {
        Text(
            text = stringResource(if (form.isEditing) R.string.form_title_edit else R.string.form_title_plant),
            style = MaterialTheme.typography.titleLarge,
        )
        NameField(
            value = form.cropName,
            onValueChange = onCropNameChange,
            label = stringResource(R.string.form_crop),
            placeholder = stringResource(R.string.form_crop_placeholder),
            suggestions = form.cropSuggestions,
            imeAction = ImeAction.Next,
        )
        NameField(
            value = form.variety,
            onValueChange = onVarietyChange,
            label = stringResource(R.string.form_variety),
            placeholder = stringResource(R.string.form_variety_placeholder),
            suggestions = form.varietySuggestions,
            imeAction = ImeAction.Done,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
            PlantCountStepper(count = form.plantCount, onCountChange = onPlantCountChange)
            Column(modifier = Modifier.weight(1f)) {
                DateField(
                    label = stringResource(R.string.form_planting_date),
                    date = form.plantedDate,
                    onDateChange = onPlantedDateChange,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = plantingDateHint(form.plantedDate, today),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = Spacing.ExtraSmall, top = Spacing.ExtraSmall),
                )
            }
        }
        form.errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small, Alignment.End),
        ) {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
            Button(onClick = onSave, enabled = form.canSave) { Text(stringResource(R.string.form_save)) }
        }
    }
}

/** A text field with tappable suggestions from names used before. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NameField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    suggestions: List<String>,
    imeAction: ImeAction,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = imeAction),
            modifier = Modifier.fillMaxWidth(),
        )
        if (suggestions.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
                suggestions.forEach { suggestion ->
                    SuggestionChip(onClick = { onValueChange(suggestion) }, label = { Text(suggestion) })
                }
            }
        }
    }
}

@Composable
private fun PlantCountStepper(count: Int, onCountChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
        Text(
            text = stringResource(R.string.form_plants),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .height(StepperHeight)
                .border(StepperBorderWidth, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val fewer = stringResource(R.string.form_fewer_plants)
            val more = stringResource(R.string.form_more_plants)
            IconButton(
                onClick = { onCountChange(count - 1) },
                enabled = count > 1,
                modifier = Modifier.semantics { contentDescription = fewer },
            ) {
                Text(stringResource(R.string.form_minus), style = MaterialTheme.typography.titleLarge)
            }
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(StepperValueWidth),
            )
            IconButton(
                onClick = { onCountChange(count + 1) },
                modifier = Modifier.semantics { contentDescription = more },
            ) {
                Text(stringResource(R.string.form_plus), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

/** "Today", "Planned · 3 days from now", or nothing for a past date. */
@Composable
private fun plantingDateHint(plantedDate: LocalDate, today: LocalDate): String {
    val daysAhead = daysBetween(today, plantedDate)
    return when {
        daysAhead > 0 -> pluralStringResource(R.plurals.form_date_planned, daysAhead, daysAhead)
        daysAhead == 0 -> stringResource(R.string.form_date_today)
        else -> ""
    }
}

@Preview
@Composable
private fun PlantingFormPreview() {
    GardenTheme {
        PlantingFormContent(
            form = PlantingForm(
                square = Square(1, 5, 2),
                editingPlantingId = null,
                plantedDate = PlantingPreviewData.today,
                cropName = "To",
                cropSuggestions = listOf("Tomato", "Tomatillo"),
            ),
            today = PlantingPreviewData.today,
            onCropNameChange = {},
            onVarietyChange = {},
            onPlantCountChange = {},
            onPlantedDateChange = {},
            onCancel = {},
            onSave = {},
        )
    }
}
