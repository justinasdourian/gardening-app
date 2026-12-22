package com.gardeningapp.ui.planting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.GardenSheetProperties
import com.gardeningapp.ui.components.Tag
import com.gardeningapp.ui.components.TagKind
import com.gardeningapp.ui.components.relativeDay
import com.gardeningapp.ui.components.toDisplayString
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.LocalDate

private val CropIconSize = 64.dp

/** What is in a planting, with Edit and Clear. [packet] is the one it was planted from, if any. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlantingDetailsSheet(
    planting: Planting,
    packet: SeedPacket?,
    today: LocalDate,
    onEditClick: () -> Unit,
    onClearClick: () -> Unit,
    onNotesClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // A tall sheet stops below the status bar, whose icons are white.
        modifier = modifier.statusBarsPadding(),
        // Fully expanded only: a half-open sheet would hide Clear and Edit.
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        properties = GardenSheetProperties,
    ) {
        PlantingDetails(planting, packet, today, onEditClick, onClearClick, onNotesClick)
    }
}

@Composable
private fun PlantingDetails(
    planting: Planting,
    packet: SeedPacket?,
    today: LocalDate,
    onEditClick: () -> Unit,
    onClearClick: () -> Unit,
    onNotesClick: () -> Unit,
) {
    val isPlanned = planting.isPlanned(today)
    Column(
        // Large text can make the sheet taller than the screen, and Clear and Edit sit at the bottom.
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(start = Spacing.ExtraLarge, end = Spacing.ExtraLarge, bottom = Spacing.ExtraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Large),
        ) {
            CropIcon(planting.cropName, isPlanned, CropIconSize)
            Column {
                Text(planting.cropName, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = planting.variety ?: stringResource(R.string.details_no_variety),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        PlantingTags(planting, today)
        if (packet != null && !packet.growing.isEmpty) PacketEstimateCard(planting, packet, today)
        NotesCard(notes = planting.notes, onClick = onNotesClick)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onClearClick) {
                Text(
                    text = stringResource(if (isPlanned) R.string.details_cancel_plan else R.string.details_clear),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(onClick = onEditClick) { Text(stringResource(R.string.details_edit)) }
        }
    }
}

/** When it went in or will, and how many plants, or that it was sown. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlantingTags(planting: Planting, today: LocalDate) {
    val isPlanned = planting.isPlanned(today)
    val date = planting.plantedDate.toDisplayString()
    val kind = if (isPlanned) TagKind.Plan else TagKind.Date
    val dateText = when {
        isPlanned -> R.string.details_planned_for
        planting.sowing == Sowing.Sown -> R.string.details_sown_on
        else -> R.string.details_planted_on
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
        verticalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        Tag(stringResource(dateText, date), kind)
        Tag(relativeDay(planting.plantedDate, today), kind)
        if (planting.sowing == Sowing.Sown) {
            Tag(stringResource(R.string.details_sown), TagKind.Count)
        } else {
            planting.plantCount?.let { Tag(pluralStringResource(R.plurals.plant_count, it, it), TagKind.Count) }
        }
    }
}

@Preview
@Composable
private fun PlantingDetailsPreview() {
    GardenTheme {
        PlantingDetails(
            planting = PlantingPreviewData.garlic,
            packet = PlantingPreviewData.garlicPacket,
            today = PlantingPreviewData.today,
            onEditClick = {},
            onClearClick = {},
            onNotesClick = {},
        )
    }
}

@Preview
@Composable
private fun PlannedPlantingDetailsPreview() {
    GardenTheme {
        PlantingDetails(
            planting = PlantingPreviewData.peas,
            packet = null,
            today = PlantingPreviewData.today,
            onEditClick = {},
            onClearClick = {},
            onNotesClick = {},
        )
    }
}
