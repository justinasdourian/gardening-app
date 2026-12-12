package com.gardeningapp.ui.seeds

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.PacketDetails
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.GardenSheetProperties
import com.gardeningapp.ui.components.SeedAmountPicker
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val CropIconSize = 40.dp
private val ActionHeight = 44.dp
private val OutlineWidth = 1.5.dp
private val EditIconSize = 18.dp
private val PencilIcon = strokeIcon("Edit", "M5 19l1-4L16 5l3 3L9 18z")

/** A packet's sheet: how much is left, what was planted from it, Edit, and Delete while nothing has been planted. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PacketSheet(
    details: PacketDetails,
    currentYear: Int,
    canDelete: Boolean,
    onAmountChange: (SeedAmount) -> Unit,
    onOpenPlanting: (plantingId: Long) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier.statusBarsPadding(),
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        properties = GardenSheetProperties,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Spacing.ExtraLarge)
                .padding(bottom = Spacing.ExtraLarge),
            verticalArrangement = Arrangement.spacedBy(Spacing.Large),
        ) {
            PacketHeader(details.packet, currentYear)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
                Text(
                    text = stringResource(R.string.packet_sheet_amount),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                SeedAmountPicker(selected = details.packet.amount, onSelect = onAmountChange)
                Text(
                    text = estimateLine(details.packet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PlantedFrom(details, onOpenPlanting)
            details.packet.notes?.let { Notes(it) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.heightIn(min = ActionHeight),
                    border = BorderStroke(OutlineWidth, MaterialTheme.colorScheme.primary),
                ) {
                    Icon(PencilIcon, contentDescription = null, modifier = Modifier.size(EditIconSize))
                    Spacer(Modifier.width(Spacing.Small))
                    Text(stringResource(R.string.packet_sheet_edit), fontWeight = FontWeight.SemiBold)
                }
                if (canDelete) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = stringResource(R.string.packet_sheet_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            if (!canDelete) {
                Text(
                    text = stringResource(R.string.packet_sheet_keeps_history),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PacketHeader(packet: SeedPacket, currentYear: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CropIcon(packet.cropName, isPlanned = false, size = CropIconSize)
            Column {
                Text(
                    text = packet.variety ?: stringResource(R.string.seeds_no_variety),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = packet.cropName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        PacketFacts(packet, currentYear)
    }
}

/** "2025 · 1 year old · Baker Creek · Packet of 30": whatever is known, in that order. Each fact stays on one line. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PacketFacts(packet: SeedPacket, currentYear: Int) {
    val facts = listOfNotNull(
        packetAgeText(packet.year, currentYear),
        packet.source,
        packet.seedCount?.let { stringResource(R.string.packet_sheet_facts_count, it) },
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        facts.forEachIndexed { index, fact ->
            Text(
                text = if (index < facts.lastIndex) "$fact ·" else fact,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Used up…", "About 15 of 30 left" or the like, for a packet's amount. */
@Composable
internal fun estimateLine(packet: SeedPacket): String {
    val count = packet.seedCount
    val estimate = seedEstimate(packet.amount, count)
    return when {
        packet.isUsedUp -> stringResource(R.string.packet_sheet_used_up)

        count == null -> stringResource(R.string.packet_sheet_estimate_none)

        estimate is SeedEstimate.About ->
            pluralStringResource(R.plurals.packet_sheet_estimate_about, count, estimate.count, count)

        else -> pluralStringResource(R.plurals.packet_sheet_estimate_all, count, count)
    }
}

@Composable
private fun Notes(notes: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Text(
            text = stringResource(R.string.packet_sheet_notes),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Text(text = notes, style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview
@Composable
private fun PacketSheetPreview() {
    GardenTheme {
        PacketSheet(
            details = SeedsPreviewData.details,
            currentYear = SeedsPreviewData.YEAR,
            canDelete = false,
            onAmountChange = {},
            onOpenPlanting = {},
            onEdit = {},
            onDelete = {},
            onDismiss = {},
        )
    }
}
