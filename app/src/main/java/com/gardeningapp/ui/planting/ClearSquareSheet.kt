package com.gardeningapp.ui.planting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Planting
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.cancel
import com.gardeningapp.shared.resources.clear_body
import com.gardeningapp.shared.resources.clear_body_harvests
import com.gardeningapp.shared.resources.clear_confirm
import com.gardeningapp.shared.resources.clear_date_hint
import com.gardeningapp.shared.resources.clear_removal_date
import com.gardeningapp.shared.resources.clear_title
import com.gardeningapp.shared.resources.notes_hint
import com.gardeningapp.shared.resources.notes_optional_label
import com.gardeningapp.shared.resources.notes_placeholder
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.DateField
import com.gardeningapp.ui.components.GardenSheetProperties
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.components.relativeDay
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val CropIconSize = 40.dp
private const val NOTES_MIN_LINES = 5

/** Asks when the crop came out, since clearing is often logged late, and for notes on how it did. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClearSquareSheet(
    planting: Planting,
    removedDate: LocalDate,
    latestDate: LocalDate,
    notes: String,
    today: LocalDate,
    errorRes: StringResource?,
    onRemovedDateChange: (LocalDate) -> Unit,
    onNotesChange: (String) -> Unit,
    onNotesLeave: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    /** The earliest it can have come out after her harvest, or null for any day since planting. */
    earliestDate: LocalDate? = null,
    hasHarvests: Boolean = false,
) {
    ModalBottomSheet(
        onDismissRequest = onCancel,
        // A tall sheet stops below the status bar, whose icons are white.
        modifier = modifier.statusBarsPadding(),
        // Fully expanded only: a half-open sheet would hide the Clear button.
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        properties = GardenSheetProperties,
    ) {
        ClearSquareContent(
            planting = planting,
            removedDate = removedDate,
            latestDate = latestDate,
            notes = notes,
            today = today,
            errorRes = errorRes,
            onRemovedDateChange = onRemovedDateChange,
            onNotesChange = onNotesChange,
            onNotesLeave = onNotesLeave,
            onConfirm = onConfirm,
            onCancel = onCancel,
            earliestDate = earliestDate,
            hasHarvests = hasHarvests,
        )
    }
}

/** The sheet without its window, which a test can't capture. */
@Composable
internal fun ClearSquareContent(
    planting: Planting,
    removedDate: LocalDate,
    latestDate: LocalDate,
    notes: String,
    today: LocalDate,
    errorRes: StringResource?,
    onRemovedDateChange: (LocalDate) -> Unit,
    onNotesChange: (String) -> Unit,
    onNotesLeave: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    earliestDate: LocalDate? = null,
    hasHarvests: Boolean = false,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.ExtraLarge, end = Spacing.ExtraLarge, bottom = Spacing.ExtraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.Large),
    ) {
        ClearHeading(planting.cropName, planting.variety, hasHarvests)
        DateField(
            label = stringResource(Res.string.clear_removal_date),
            date = removedDate,
            onDateChange = onRemovedDateChange,
            modifier = Modifier.fillMaxWidth(),
            hint = removalDateHint(planting.plantedDate, removedDate, today),
            // The data layer rejects removal before planting or a harvest, so don't offer those dates.
            earliestDate = earliestDate ?: planting.plantedDate,
            // A future removal would hide the crop from the map today, so only today or earlier.
            latestDate = latestDate,
        )
        var hadNotesFocus by remember { mutableStateOf(false) }
        LabeledTextField(
            value = notes,
            onValueChange = onNotesChange,
            label = stringResource(Res.string.notes_optional_label),
            placeholder = stringResource(Res.string.notes_placeholder),
            hint = stringResource(Res.string.notes_hint),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = NOTES_MIN_LINES),
            modifier = Modifier.fillMaxWidth().onFocusChanged {
                if (hadNotesFocus && !it.hasFocus) onNotesLeave()
                hadNotesFocus = it.hasFocus
            },
        )
        errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small, Alignment.End),
        ) {
            TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) }
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) {
                Text(stringResource(Res.string.clear_confirm))
            }
        }
    }
}

@Composable
private fun ClearHeading(cropName: String, variety: String?, hasHarvests: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        CropIcon(cropName, variety, isPlanned = false, size = CropIconSize)
        Column {
            Text(stringResource(Res.string.clear_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = stringResource(
                    if (hasHarvests) Res.string.clear_body_harvests else Res.string.clear_body,
                    cropName.lowercase(),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Today · 4 days in the ground". */
@Composable
private fun removalDateHint(plantedDate: LocalDate, removedDate: LocalDate, today: LocalDate): String {
    val daysInGround = daysBetween(plantedDate, removedDate)
    return pluralStringResource(
        Res.plurals.clear_date_hint,
        daysInGround,
        relativeDay(removedDate, today),
        daysInGround.toWholeNumber(),
    )
}

@Preview
@Composable
private fun ClearSquareContentPreview() {
    GardenTheme {
        ClearSquareContent(
            planting = PlantingPreviewData.garlic,
            removedDate = PlantingPreviewData.today,
            latestDate = PlantingPreviewData.today,
            notes = "Small bulbs this year.",
            today = PlantingPreviewData.today,
            errorRes = null,
            onRemovedDateChange = {},
            onNotesChange = {},
            onNotesLeave = {},
            onConfirm = {},
            onCancel = {},
        )
    }
}
