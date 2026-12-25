package com.gardeningapp.ui.seeds

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.seeds_hidden_used_up
import com.gardeningapp.shared.resources.seeds_open_crop
import com.gardeningapp.shared.resources.seeds_packet_count
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val CropIconSize = 32.dp
private val MoreIcon = strokeIcon("More", "M5.5 12h.01M12 12h.01M18.5 12h.01")

/** The Add a packet pill (button plus gap) at normal font size; it grows with the font scale. */
private val ListBottomClearance = 84.dp

/** Packets under their crop's heading, with a line at the end for hidden used-up packets. */
@Composable
internal fun SeedsList(
    list: SeedList,
    onOpenPacket: (packetId: Long) -> Unit,
    onOpenCrop: (cropId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            bottom =
                ListBottomClearance * fontScale,
        ),
    ) {
        list.crops.forEach { crop ->
            item(key = "crop-${crop.cropId}") { CropHeading(crop, onClick = { onOpenCrop(crop.cropId) }) }
            items(crop.packets, key = { it.id }) { PacketRow(it, onClick = { onOpenPacket(it.id) }) }
        }
        if (list.hiddenUsedUp > 0) item(key = "hidden") { HiddenUsedUp(list.hiddenUsedUp) }
    }
}

@Composable
private fun CropHeading(crop: SeedCrop, onClick: () -> Unit) {
    val clickLabel = stringResource(Res.string.seeds_open_crop, crop.name)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = clickLabel, onClick = onClick)
            .padding(
                start = Spacing.Large,
                top = Spacing.Large,
                end = Spacing.Small,
                bottom = Spacing.Small,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
    ) {
        CropIcon(crop.name, variety = null, isPlanned = false, size = CropIconSize)
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            Text(
                text = crop.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Text(
                text = pluralStringResource(
                    Res.plurals.seeds_packet_count,
                    crop.packets.size,
                    crop.packets.size.toWholeNumber(),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            MoreIcon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(Spacing.Medium),
        )
    }
}

@Composable
private fun HiddenUsedUp(count: Int) {
    Column {
        HorizontalDivider(modifier = Modifier.padding(horizontal = Spacing.Large, vertical = Spacing.Large))
        Text(
            text = pluralStringResource(Res.plurals.seeds_hidden_used_up, count, count.toWholeNumber()),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.Large),
        )
    }
}
