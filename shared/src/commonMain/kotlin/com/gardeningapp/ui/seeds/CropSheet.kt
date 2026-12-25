package com.gardeningapp.ui.seeds

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.CropDetails
import com.gardeningapp.data.CropVariety
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.crop_sheet_hint
import com.gardeningapp.shared.resources.crop_sheet_plantings
import com.gardeningapp.shared.resources.crop_sheet_usage_separator
import com.gardeningapp.shared.resources.crop_sheet_varieties
import com.gardeningapp.shared.resources.rename_content_description
import com.gardeningapp.shared.resources.seeds_packet_count
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.GardenSheetProperties
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val CropIconSize = 48.dp
private val RowHeight = 56.dp
private val PencilIcon = strokeIcon("Rename", "M4 20h4L19 9l-4-4L4 16v4zM13.5 6.5l4 4")
private val ChevronIcon = strokeIcon("Open", "M9 6l6 6-6 6")

/**
 * A crop's sheet: its name with a pencil to rename it everywhere, and its varieties. A variety opens its newest
 * packet ([onOpenPacket]), or its newest planting in History details ([onOpenPlanting]) when it has no packet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropSheet(
    details: CropDetails,
    onRename: () -> Unit,
    onOpenPacket: (packetId: Long) -> Unit,
    onOpenPlanting: (plantingId: Long) -> Unit,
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
            CropHeader(details, onRename)
            Text(
                text = stringResource(Res.string.crop_sheet_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (details.varieties.isNotEmpty()) {
                Varieties(details.varieties, onOpenPacket, onOpenPlanting)
            }
        }
    }
}

@Composable
private fun CropHeader(details: CropDetails, onRename: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        CropIcon(details.name, variety = null, isPlanned = false, size = CropIconSize)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = details.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = usageText(details.packets, details.plantings),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onRename) {
            Icon(PencilIcon, contentDescription = stringResource(Res.string.rename_content_description, details.name))
        }
    }
}

@Composable
private fun Varieties(
    varieties: List<CropVariety>,
    onOpenPacket: (packetId: Long) -> Unit,
    onOpenPlanting: (plantingId: Long) -> Unit,
) {
    Column {
        Text(
            text = stringResource(Res.string.crop_sheet_varieties),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = Spacing.ExtraSmall),
        )
        varieties.forEachIndexed { index, variety ->
            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            VarietyRow(
                variety = variety,
                onClick = {
                    variety.newestPacketId?.let(onOpenPacket) ?: variety.newestPlantingId?.let(onOpenPlanting)
                },
            )
        }
    }
}

@Composable
private fun VarietyRow(variety: CropVariety, onClick: () -> Unit) {
    val isOpenable = variety.newestPacketId != null || variety.newestPlantingId != null
    Row(
        modifier = Modifier
            .heightIn(min = RowHeight)
            .then(if (isOpenable) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = Spacing.Small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = variety.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = usageText(variety.packets, variety.plantings),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isOpenable) Icon(ChevronIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** "2 packets · 3 plantings", leaving out a zero count. */
@Composable
private fun usageText(packets: Int, plantings: Int): String {
    val parts = listOfNotNull(
        packets.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.seeds_packet_count, it, it.toWholeNumber()) },
        plantings.takeIf {
            it > 0
        }?.let { pluralStringResource(Res.plurals.crop_sheet_plantings, it, it.toWholeNumber()) },
    )
    return parts.joinToString(stringResource(Res.string.crop_sheet_usage_separator))
}

@Preview
@Composable
private fun CropSheetPreview() {
    GardenTheme {
        CropSheet(
            details = SeedsPreviewData.cropDetails,
            onRename = {},
            onOpenPacket = {},
            onOpenPlanting = {},
            onDismiss = {},
        )
    }
}
