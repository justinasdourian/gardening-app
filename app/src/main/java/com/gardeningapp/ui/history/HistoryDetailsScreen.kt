package com.gardeningapp.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.HistoryEntry
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.DetailRow
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.MessageHost
import com.gardeningapp.ui.components.outdentTextButton
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.components.toDisplayString
import com.gardeningapp.ui.planting.daysBetween
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate

private val CropIconSize = 72.dp
private val BackIcon = strokeIcon("Back", "M19 12H5M11 6l-6 6 6 6")
private val PencilIcon = strokeIcon("Rename", "M4 20h4L19 9l-4-4L4 16v4zM13.5 6.5l4 4")
private val ChevronIcon = strokeIcon("Open", "M9 6l6 6-6 6")
private val PencilSize = 20.dp

/**
 * How one planting went: where and when it grew, the packet it came from ([seedPacket], opened by [onOpenPacket]),
 * and its notes. A crop or variety with no packets has a pencil, since its sheet on the Seeds tab can't rename it:
 * [onRenameCrop] and [onRenameVariety] are null where it isn't offered, and [onUndoClear] unless the planting can be put
 * back. [message] shows at the bottom.
 */
@Composable
fun HistoryDetailsScreen(
    entry: HistoryEntry?,
    today: LocalDate,
    onBack: () -> Unit,
    onNotesClick: () -> Unit,
    modifier: Modifier = Modifier,
    seedPacket: SeedPacket? = null,
    onOpenPacket: () -> Unit = {},
    onRenameCrop: (() -> Unit)? = null,
    onRenameVariety: (() -> Unit)? = null,
    onUndoClear: (() -> Unit)? = null,
    message: Message? = null,
    onMessageDismiss: (Message) -> Unit = {},
    onUndo: (Message) -> Unit = {},
    harvests: List<Harvest> = emptyList(),
    onEditHarvest: (Harvest) -> Unit = {},
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(modifier = Modifier.safeDrawingPadding()) {
            Column {
                BackHeader(onBack)
                if (entry != null) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.Small),
                        verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge),
                    ) {
                        CropHeading(entry.planting, onRenameCrop, onRenameVariety)
                        Facts(entry, today, seedPacket, onOpenPacket)
                        onUndoClear?.let {
                            TextButton(onClick = it, modifier = Modifier.outdentTextButton()) {
                                Text(stringResource(R.string.history_undo_clear))
                            }
                        }
                        HorizontalDivider()
                        Notes(entry.planting.notes, onNotesClick)
                        if (harvests.isNotEmpty()) HistoryHarvests(harvests, today, onEditHarvest)
                    }
                }
            }
            MessageHost(message, today, onMessageDismiss, onUndo, Modifier.align(Alignment.BottomCenter))
        }
    }
}

@Composable
private fun BackHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.Small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall),
    ) {
        IconButton(onClick = onBack) {
            Icon(BackIcon, contentDescription = stringResource(R.string.history_back))
        }
        Text(stringResource(R.string.tab_history), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun CropHeading(planting: Planting, onRenameCrop: (() -> Unit)?, onRenameVariety: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        CropIcon(planting.cropName, planting.variety, isPlanned = false, size = CropIconSize)
        Column {
            NameLine(planting.cropName, MaterialTheme.typography.headlineSmall, planting.cropName, onRenameCrop)
            NameLine(
                text = planting.variety ?: stringResource(R.string.details_no_variety),
                style = MaterialTheme.typography.titleMedium,
                name = planting.variety.orEmpty(),
                onRename = onRenameVariety,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A name with a pencil after it when it can be renamed here. */
@Composable
private fun NameLine(
    text: String,
    style: TextStyle,
    name: String,
    onRename: (() -> Unit)?,
    color: Color = Color.Unspecified,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = style, color = color, modifier = Modifier.weight(1f, fill = false))
        if (onRename != null) {
            IconButton(onClick = onRename) {
                Icon(
                    PencilIcon,
                    contentDescription = stringResource(R.string.rename_content_description, name),
                    modifier = Modifier.size(PencilSize),
                )
            }
        }
    }
}

@Composable
private fun Facts(entry: HistoryEntry, today: LocalDate, seedPacket: SeedPacket?, onOpenPacket: () -> Unit) {
    val planting = entry.planting
    val removed = planting.removedDate
    val days = daysBetween(planting.plantedDate, removed ?: today)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        DetailRow(stringResource(R.string.history_bed), entry.bedName)
        planting.plantCount?.let {
            DetailRow(
                label = stringResource(R.string.details_plants),
                value = pluralStringResource(R.plurals.plant_count, it, it),
            )
        }
        DetailRow(
            label = stringResource(
                if (planting.sowing == Sowing.Sown) R.string.details_sown else R.string.details_planted,
            ),
            value = planting.plantedDate.toDisplayString(),
        )
        HarvestRow(planting, today)
        DetailRow(
            label = stringResource(R.string.history_came_out),
            value = removed?.toDisplayString() ?: stringResource(R.string.history_still_growing),
        )
        DetailRow(
            label = stringResource(if (removed == null) R.string.history_growing_for else R.string.history_grew_for),
            value = if (removed != null && days == 0) {
                stringResource(R.string.history_same_day)
            } else {
                pluralStringResource(R.plurals.history_days, days, days)
            },
        )
        seedPacket?.let { SeedsRow(it, onOpenPacket) }
    }
}

/** The packet the planting came from, such as "Sungold · 2025", which opens its sheet. */
@Composable
private fun SeedsRow(packet: SeedPacket, onClick: () -> Unit) {
    val name = packet.variety ?: packet.cropName
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DetailRow(
            label = stringResource(R.string.details_seeds),
            value = packet.year?.let { stringResource(R.string.details_seeds_value, name, it) } ?: name,
            modifier = Modifier.weight(1f),
        )
        Icon(ChevronIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Notes(notes: String?, onNotesClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.notes_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onNotesClick) {
                Text(stringResource(if (notes == null) R.string.notes_add else R.string.notes_edit))
            }
        }
        if (notes == null) {
            Text(
                text = stringResource(R.string.notes_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(notes, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Preview
@Composable
private fun HistoryDetailsPreview() {
    GardenTheme {
        HistoryDetailsScreen(
            entry = HistoryPreviewData.entry,
            today = LocalDate(2027, 10, 4),
            onBack = {},
            onNotesClick = {},
        )
    }
}
