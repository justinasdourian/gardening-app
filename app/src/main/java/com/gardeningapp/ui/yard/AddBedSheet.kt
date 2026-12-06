package com.gardeningapp.ui.yard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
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
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val StepperHeight = 56.dp
private val StepperValueWidth = 36.dp
private val StepperBorderWidth = 1.dp
private val PreviewAreaHeight = 136.dp
private val PreviewFootPx = 11.dp
private val PreviewFramePadding = 2.dp
private val PRESETS = listOf(4 to 8, 4 to 4, 3 to 6, 2 to 8)

/** Asks for a new bed's name and size. A bed's size can't change once added. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBedSheet(
    form: AddBedForm,
    onNameChange: (String) -> Unit,
    onSizeChange: (width: Int, length: Int) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onCancel,
        modifier = modifier,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        AddBedContent(form, onNameChange, onSizeChange, onCancel, onConfirm)
    }
}

@Composable
private fun AddBedContent(
    form: AddBedForm,
    onNameChange: (String) -> Unit,
    onSizeChange: (width: Int, length: Int) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.ExtraLarge, end = Spacing.ExtraLarge, bottom = Spacing.ExtraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.Large),
    ) {
        Text(text = stringResource(R.string.add_bed_title), style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(
            value = form.name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.add_bed_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
                SizeStepper(
                    label = stringResource(R.string.add_bed_width),
                    value = form.width,
                    lessDescription = stringResource(R.string.add_bed_narrower),
                    moreDescription = stringResource(R.string.add_bed_wider),
                    onValueChange = { onSizeChange(it, form.length) },
                )
                SizeStepper(
                    label = stringResource(R.string.add_bed_length),
                    value = form.length,
                    lessDescription = stringResource(R.string.add_bed_shorter),
                    moreDescription = stringResource(R.string.add_bed_longer),
                    onValueChange = { onSizeChange(form.width, it) },
                )
            }
            SizePreview(form, modifier = Modifier.weight(1f))
        }
        SizePresets(form, onSizeChange)
        Text(
            text = stringResource(R.string.add_bed_size_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        form.errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small, Alignment.End),
        ) {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
            Button(onClick = onConfirm, enabled = form.canAdd) { Text(stringResource(R.string.add_bed_confirm)) }
        }
    }
}

@Composable
private fun SizeStepper(
    label: String,
    value: Int,
    lessDescription: String,
    moreDescription: String,
    onValueChange: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .height(StepperHeight)
                .border(StepperBorderWidth, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.extraSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { onValueChange(value - 1) },
                enabled = value > GardenRepository.BED_SIZE_RANGE.first,
                modifier = Modifier.semantics { contentDescription = lessDescription },
            ) {
                Text(stringResource(R.string.form_minus), style = MaterialTheme.typography.titleLarge)
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(StepperValueWidth),
            )
            IconButton(
                onClick = { onValueChange(value + 1) },
                enabled = value < GardenRepository.BED_SIZE_RANGE.last,
                modifier = Modifier.semantics { contentDescription = moreDescription },
            ) {
                Text(stringResource(R.string.form_plus), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

/** A to-scale sketch of the bed being added, with its size under it. */
@Composable
private fun SizePreview(form: AddBedForm, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.height(PreviewAreaHeight),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.Small, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(
                    width = PreviewFootPx * form.width + PreviewFramePadding * 2,
                    height = PreviewFootPx * form.length + PreviewFramePadding * 2,
                )
                .background(GardenTheme.colors.bedFrame, MaterialTheme.shapes.extraSmall)
                .padding(PreviewFramePadding)
                .background(GardenTheme.colors.soil),
        )
        Text(
            text = pluralStringResource(
                R.plurals.add_bed_summary,
                form.squareCount,
                form.width,
                form.length,
                form.squareCount,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SizePresets(form: AddBedForm, onSizeChange: (width: Int, length: Int) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        for ((width, length) in PRESETS) {
            FilterChip(
                selected = form.width == width && form.length == length,
                onClick = { onSizeChange(width, length) },
                label = { Text(stringResource(R.string.add_bed_preset, width, length)) },
            )
        }
    }
}

@Preview
@Composable
private fun AddBedContentPreview() {
    GardenTheme {
        AddBedContent(
            form = AddBedForm(name = "Bed 3"),
            onNameChange = {},
            onSizeChange = { _, _ -> },
            onCancel = {},
            onConfirm = {},
        )
    }
}
