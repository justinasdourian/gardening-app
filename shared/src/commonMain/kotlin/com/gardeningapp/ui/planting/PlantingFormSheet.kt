package com.gardeningapp.ui.planting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.CropSuggestion
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.cancel
import com.gardeningapp.shared.resources.form_crop
import com.gardeningapp.shared.resources.form_crop_placeholder
import com.gardeningapp.shared.resources.form_date_planned
import com.gardeningapp.shared.resources.form_date_planned_tomorrow
import com.gardeningapp.shared.resources.form_fewer_plants
import com.gardeningapp.shared.resources.form_more_plants
import com.gardeningapp.shared.resources.form_planting_date
import com.gardeningapp.shared.resources.form_plants
import com.gardeningapp.shared.resources.form_save
import com.gardeningapp.shared.resources.form_subtitle
import com.gardeningapp.shared.resources.form_title_edit
import com.gardeningapp.shared.resources.form_title_plant
import com.gardeningapp.shared.resources.form_variety
import com.gardeningapp.shared.resources.form_variety_placeholder
import com.gardeningapp.shared.resources.notes_title
import com.gardeningapp.ui.components.CropDropdownField
import com.gardeningapp.ui.components.DateField
import com.gardeningapp.ui.components.GardenSheetProperties
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.components.NameField
import com.gardeningapp.ui.components.StepperField
import com.gardeningapp.ui.components.relativeDay
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.seeds.SeedsPreviewData
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val StepperWidth = 148.dp

/** How long the sheet's top must hold still to count as settled. */
private const val SETTLE_MILLIS = 100L

/** The notes field opens this many lines tall, so it reads as a place to write. */
private const val NOTES_MIN_LINES = 3

/**
 * Plants open ground, or edits a planting when [PlantingForm.isEditing]. [onTopChange] reports where the sheet's top
 * settles, in screen pixels, so the map can keep the planting above it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantingFormSheet(
    form: PlantingForm,
    today: LocalDate,
    onCropNameChange: (String) -> Unit,
    onVarietyChange: (String) -> Unit,
    onSowingChange: (Sowing) -> Unit,
    onPlantCountChange: (Int) -> Unit,
    onPlantedDateChange: (LocalDate) -> Unit,
    onNotesChange: (String) -> Unit,
    onPacketPick: (packetId: Long) -> Unit,
    onNewPacketClick: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onTopChange: (Float) -> Unit = {},
) {
    var top by remember { mutableStateOf<Float?>(null) }
    val currentTopChange by rememberUpdatedState(onTopChange)
    // The sheet slides in, so only where it comes to rest is reported.
    LaunchedEffect(top) {
        val settled = top ?: return@LaunchedEffect
        delay(SETTLE_MILLIS)
        currentTopChange(settled)
    }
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
        dragHandle = {
            BottomSheetDefaults.DragHandle(Modifier.onGloballyPositioned { top = it.positionOnScreen().y })
        },
        properties = GardenSheetProperties,
    ) {
        PlantingFormContent(
            form = form,
            today = today,
            onCropNameChange = onCropNameChange,
            onVarietyChange = onVarietyChange,
            onSowingChange = onSowingChange,
            onPlantCountChange = onPlantCountChange,
            onPlantedDateChange = onPlantedDateChange,
            onNotesChange = onNotesChange,
            onPacketPick = onPacketPick,
            onNewPacketClick = onNewPacketClick,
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
    onSowingChange: (Sowing) -> Unit,
    onPlantCountChange: (Int) -> Unit,
    onPlantedDateChange: (LocalDate) -> Unit,
    onNotesChange: (String) -> Unit,
    onPacketPick: (packetId: Long) -> Unit,
    onNewPacketClick: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.ExtraLarge, end = Spacing.ExtraLarge, bottom = Spacing.ExtraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
    ) {
        FormTitle(form)
        CropDropdownField(
            value = form.cropName,
            onValueChange = onCropNameChange,
            label = stringResource(Res.string.form_crop),
            placeholder = stringResource(Res.string.form_crop_placeholder),
            suggestions = form.cropSuggestions,
        )
        if (form.cropName.isNotBlank()) {
            FromYourSeeds(
                packets = form.packets,
                picked = form.pickedPacket,
                onPick = onPacketPick,
                onNewPacketClick = onNewPacketClick,
            )
        }
        NameField(
            value = form.variety,
            onValueChange = onVarietyChange,
            label = stringResource(Res.string.form_variety),
            placeholder = stringResource(Res.string.form_variety_placeholder),
            suggestions = form.varietySuggestions,
            imeAction = ImeAction.Done,
        )
        SowingField(sowing = form.sowing, onSowingChange = onSowingChange)
        PlantsAndDate(form, today, onPlantCountChange, onPlantedDateChange)
        LabeledTextField(
            value = form.notes,
            onValueChange = onNotesChange,
            label = stringResource(Res.string.notes_title),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = NOTES_MIN_LINES),
        )
        form.errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Small, Alignment.End),
        ) {
            TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel)) }
            Button(onClick = onSave, enabled = form.canSave) { Text(stringResource(Res.string.form_save)) }
        }
    }
}

/** "What's going in here?" over the bed and the area's size, or "Edit planting" alone. */
@Composable
private fun FormTitle(form: PlantingForm) {
    if (form.isEditing) {
        Text(text = stringResource(Res.string.form_title_edit), style = MaterialTheme.typography.headlineSmall)
        return
    }
    Column {
        Text(text = stringResource(Res.string.form_title_plant), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(Res.string.form_subtitle, form.bedName, areaSizeText(form.drawnArea)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** From this font scale up the date gets the whole width, so it shows its year. */
private const val STACK_FROM_FONT_SCALE = 1.5f

@Composable
private fun PlantsAndDate(
    form: PlantingForm,
    today: LocalDate,
    onPlantCountChange: (Int) -> Unit,
    onPlantedDateChange: (LocalDate) -> Unit,
) {
    val plants: @Composable () -> Unit = {
        if (form.hasPlantCount) {
            StepperField(
                label = stringResource(Res.string.form_plants),
                value = form.plantCount,
                range = 1..Int.MAX_VALUE,
                lessDescription = stringResource(Res.string.form_fewer_plants),
                moreDescription = stringResource(Res.string.form_more_plants),
                onValueChange = onPlantCountChange,
                modifier = Modifier.width(StepperWidth),
            )
        }
    }
    val date: @Composable (Modifier) -> Unit = { modifier ->
        DateField(
            label = stringResource(Res.string.form_planting_date),
            date = form.plantedDate,
            onDateChange = onPlantedDateChange,
            hint = plantingDateHint(form.plantedDate, today),
            latestDate = form.latestDate,
            modifier = modifier,
        )
    }
    if (LocalDensity.current.fontScale >= STACK_FROM_FONT_SCALE) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
            plants()
            date(Modifier.fillMaxWidth())
        }
    } else {
        // Top-aligned so the hint under the date never pushes the two boxes out of line.
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large), verticalAlignment = Alignment.Top) {
            plants()
            date(Modifier.weight(1f))
        }
    }
}

/** "4 days ago", "Today", "Planned · tomorrow" or "Planned · in 21 days". */
@Composable
private fun plantingDateHint(plantedDate: LocalDate, today: LocalDate): String {
    val daysAhead = daysBetween(today, plantedDate)
    return when {
        daysAhead == 1 -> stringResource(Res.string.form_date_planned_tomorrow)
        daysAhead > 1 -> pluralStringResource(Res.plurals.form_date_planned, daysAhead, daysAhead.toWholeNumber())
        else -> relativeDay(plantedDate, today)
    }
}

@Preview
@Composable
private fun PlantingFormPreview() {
    GardenTheme {
        PlantingFormContent(
            form = PlantingForm(
                bedId = 1,
                bedName = "Bed 2",
                area = BedArea.foot(5, 2),
                editingPlantingId = null,
                plantedDate = PlantingPreviewData.today.minusDays(4),
                cropName = "To",
                cropSuggestions = listOf(CropSuggestion("Tomato", 2), CropSuggestion("Tomatillo", 0)),
                packets = SeedsPreviewData.packets.take(2),
                seedPacketId = 1,
                sowing = Sowing.Planted,
            ),
            today = PlantingPreviewData.today,
            onCropNameChange = {},
            onVarietyChange = {},
            onSowingChange = {},
            onPlantCountChange = {},
            onPlantedDateChange = {},
            onNotesChange = {},
            onPacketPick = {},
            onNewPacketClick = {},
            onCancel = {},
            onSave = {},
        )
    }
}
