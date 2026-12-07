package com.gardeningapp.ui.planting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.ui.components.DateField
import com.gardeningapp.ui.components.GardenSheetProperties
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.components.StepperField
import com.gardeningapp.ui.components.relativeDay
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.LocalDate

private val StepperWidth = 148.dp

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
        // A tall sheet stops below the status bar, whose icons are white.
        modifier = modifier.statusBarsPadding(),
        // Fully expanded only: a half-open form would hide the Save button.
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        properties = GardenSheetProperties,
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
            style = MaterialTheme.typography.headlineSmall,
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
        // Top-aligned so the hint under the date never pushes the two boxes out of line.
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large), verticalAlignment = Alignment.Top) {
            StepperField(
                label = stringResource(R.string.form_plants),
                value = form.plantCount,
                range = 1..Int.MAX_VALUE,
                lessDescription = stringResource(R.string.form_fewer_plants),
                moreDescription = stringResource(R.string.form_more_plants),
                onValueChange = onPlantCountChange,
                modifier = Modifier.width(StepperWidth),
            )
            DateField(
                label = stringResource(R.string.form_planting_date),
                date = form.plantedDate,
                onDateChange = onPlantedDateChange,
                hint = plantingDateHint(form.plantedDate, today),
                modifier = Modifier.weight(1f),
            )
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
        LabeledTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            placeholder = placeholder,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = imeAction),
            modifier = Modifier.fillMaxWidth(),
        )
        if (suggestions.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
                suggestions.forEach { suggestion ->
                    SuggestionChip(
                        onClick = { onValueChange(suggestion) },
                        label = { Text(suggestion) },
                        shape = CircleShape,
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        border = null,
                    )
                }
            }
        }
    }
}

/** "4 days ago", "Today", "Planned · tomorrow" or "Planned · in 21 days". */
@Composable
private fun plantingDateHint(plantedDate: LocalDate, today: LocalDate): String {
    val daysAhead = daysBetween(today, plantedDate)
    return when {
        daysAhead == 1 -> stringResource(R.string.form_date_planned_tomorrow)
        daysAhead > 1 -> pluralStringResource(R.plurals.form_date_planned, daysAhead, daysAhead)
        else -> relativeDay(plantedDate, today)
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
                plantedDate = PlantingPreviewData.today.minusDays(4),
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
