package com.gardeningapp.ui.seeds

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.PacketDetails
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.packet_sheet_amount_description
import com.gardeningapp.shared.resources.packet_sheet_delete
import com.gardeningapp.shared.resources.packet_sheet_edit
import com.gardeningapp.shared.resources.packet_sheet_estimate_about
import com.gardeningapp.shared.resources.packet_sheet_estimate_all
import com.gardeningapp.shared.resources.packet_sheet_estimate_none
import com.gardeningapp.shared.resources.packet_sheet_estimate_none_read_only
import com.gardeningapp.shared.resources.packet_sheet_facts_seeds
import com.gardeningapp.shared.resources.packet_sheet_keeps_history
import com.gardeningapp.shared.resources.packet_sheet_notes
import com.gardeningapp.shared.resources.packet_sheet_used_up
import com.gardeningapp.shared.resources.seeds_no_variety
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.GardenSheetProperties
import com.gardeningapp.ui.components.SeedAmountIcon
import com.gardeningapp.ui.components.Tag
import com.gardeningapp.ui.components.TagKind
import com.gardeningapp.ui.components.WholeWordsText
import com.gardeningapp.ui.components.labelRes
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val CropIconSize = 40.dp
private val ActionHeight = 44.dp
private val OutlineWidth = 1.5.dp
private val EditIconSize = 18.dp
private val PencilIcon = strokeIcon("Edit", "M5 19l1-4L16 5l3 3L9 18z")

/**
 * A packet's sheet: how much is left, its growing info, what was planted from it, Edit, and Delete while nothing has
 * been planted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PacketSheet(
    details: PacketDetails,
    canDelete: Boolean,
    onOpenPlanting: (plantingId: Long) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isReadOnly: Boolean = false,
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
            PacketHeader(details.packet, isReadOnly)
            PacketGrowingInfo(details.packet.growing, isReadOnly = isReadOnly)
            PlantedFrom(details, onOpenPlanting.takeUnless { isReadOnly })
            details.packet.notes?.let { Notes(it) }
            if (!isReadOnly) PacketActions(canDelete, onEdit, onDelete)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PacketActions(canDelete: Boolean, onEdit: () -> Unit, onDelete: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        // Delete drops under Edit when their labels don't fit side by side.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedButton(
                onClick = onEdit,
                modifier = Modifier.heightIn(min = ActionHeight),
                border = BorderStroke(OutlineWidth, MaterialTheme.colorScheme.primary),
            ) {
                Icon(PencilIcon, contentDescription = null, modifier = Modifier.size(EditIconSize))
                Spacer(Modifier.width(Spacing.Small))
                Text(stringResource(Res.string.packet_sheet_edit), fontWeight = FontWeight.SemiBold)
            }
            if (canDelete) {
                TextButton(onClick = onDelete) {
                    Text(
                        text = stringResource(Res.string.packet_sheet_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        if (!canDelete) {
            Text(
                text = stringResource(Res.string.packet_sheet_keeps_history),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PacketHeader(packet: SeedPacket, isReadOnly: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CropIcon(packet.cropName, packet.variety, isPlanned = false, size = CropIconSize)
            Column {
                WholeWordsText(
                    text = packet.variety ?: stringResource(Res.string.seeds_no_variety),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = packet.cropName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        PacketFacts(packet)
        Text(
            text = estimateLine(packet, isReadOnly),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** How much is left, then the year, seed count and source, each on its own pill. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PacketFacts(packet: SeedPacket) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
        verticalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        AmountPill(packet.amount)
        Tag(packetYearText(packet.year), TagKind.Count)
        packet.seedCount?.let {
            Tag(pluralStringResource(Res.plurals.packet_sheet_facts_seeds, it, it.toWholeNumber()), TagKind.Count)
        }
        packet.source?.let { Tag(it, TagKind.Count) }
    }
}

/** Read-only: the gardener changes the amount in Edit packet. */
@Composable
private fun AmountPill(amount: SeedAmount) {
    val word = stringResource(amount.labelRes)
    val description = stringResource(Res.string.packet_sheet_amount_description, word)
    Row(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.surfaceContainer, CircleShape)
            .clearAndSetSemantics { contentDescription = description }
            .padding(horizontal = Spacing.Medium, vertical = Spacing.ExtraSmall),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SeedAmountIcon(amount)
        Text(word, style = MaterialTheme.typography.labelMedium)
    }
}

/** "Used up…", "About 15 of 30 left" or the like, for a packet's amount. */
@Composable
internal fun estimateLine(packet: SeedPacket, isReadOnly: Boolean = false): String {
    val count = packet.seedCount
    val estimate = seedEstimate(packet.amount, count)
    return when {
        packet.isUsedUp -> stringResource(Res.string.packet_sheet_used_up)

        count == null -> stringResource(
            // A read-only sheet has no way to add one, so it doesn't ask.
            if (isReadOnly) Res.string.packet_sheet_estimate_none_read_only else Res.string.packet_sheet_estimate_none,
        )

        estimate is SeedEstimate.About ->
            pluralStringResource(
                Res.plurals.packet_sheet_estimate_about,
                count,
                estimate.count.toWholeNumber(),
                count.toWholeNumber(),
            )

        else -> pluralStringResource(Res.plurals.packet_sheet_estimate_all, count, count.toWholeNumber())
    }
}

@Composable
private fun Notes(notes: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Text(
            text = stringResource(Res.string.packet_sheet_notes),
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
            canDelete = false,
            onOpenPlanting = {},
            onEdit = {},
            onDelete = {},
            onDismiss = {},
        )
    }
}
