package com.gardeningapp.ui.planting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.amount_left_skip
import com.gardeningapp.shared.resources.amount_left_title
import com.gardeningapp.shared.resources.amount_left_was_before
import com.gardeningapp.shared.resources.form_packet_title
import com.gardeningapp.shared.resources.form_save
import com.gardeningapp.shared.resources.seeds_no_variety
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.GardenSheetProperties
import com.gardeningapp.ui.components.SeedAmountPicker
import com.gardeningapp.ui.components.labelRes
import com.gardeningapp.ui.seeds.SeedsPreviewData
import com.gardeningapp.ui.seeds.estimateLine
import com.gardeningapp.ui.seeds.packetYearText
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** The icon's tinted tile is 48 dp; [CropIcon] sizes the drawing, and its tile is this much larger. */
private val TileSize = 48.dp
private const val TILE_PER_ICON = 1.25f

/**
 * Asks "How much is left?" of the packet just planted from. The estimate under the picker follows [selected].
 * Skip leaves the packet's amount as it was.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmountLeftSheet(
    packet: SeedPacket,
    selected: SeedAmount,
    onSelect: (SeedAmount) -> Unit,
    onSave: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onSkip,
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
                .navigationBarsPadding()
                .padding(horizontal = Spacing.ExtraLarge)
                .padding(bottom = Spacing.ExtraLarge),
            verticalArrangement = Arrangement.spacedBy(Spacing.Large),
        ) {
            Text(text = stringResource(Res.string.amount_left_title), style = MaterialTheme.typography.headlineSmall)
            PacketSummary(packet)
            SeedAmountPicker(selected = selected, onSelect = onSelect)
            Text(
                text = if (packet.seedCount == null && selected != SeedAmount.Empty) {
                    // A count can't be added from here, so say what the packet was instead.
                    stringResource(Res.string.amount_left_was_before, stringResource(packet.amount.labelRes))
                } else {
                    estimateLine(packet.copy(amount = selected))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onSkip) { Text(stringResource(Res.string.amount_left_skip)) }
                Button(onClick = onSave) { Text(stringResource(Res.string.form_save)) }
            }
        }
    }
}

@Composable
private fun PacketSummary(packet: SeedPacket) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(GardenTheme.colors.quietPanel, MaterialTheme.shapes.medium)
            .padding(Spacing.Medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CropIcon(packet.cropName, packet.variety, isPlanned = false, size = TileSize / TILE_PER_ICON)
        Column {
            Text(
                text = stringResource(
                    Res.string.form_packet_title,
                    packet.variety ?: stringResource(Res.string.seeds_no_variety),
                    packet.cropName,
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = listOfNotNull(packetYearText(packet.year), packet.source).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview
@Composable
private fun AmountLeftSheetPreview() {
    GardenTheme {
        Column(
            modifier = Modifier.padding(Spacing.ExtraLarge),
            verticalArrangement = Arrangement.spacedBy(Spacing.Large),
        ) {
            PacketSummary(SeedsPreviewData.packets.first())
            SeedAmountPicker(selected = SeedAmount.Some, onSelect = {})
        }
    }
}
