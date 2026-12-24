package com.gardeningapp.ui.history

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Sowing
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.HarvestBasket
import com.gardeningapp.ui.components.Tag
import com.gardeningapp.ui.components.TagKind
import com.gardeningapp.ui.components.toShortDate
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val CropIconSize = 38.dp

/** From this font scale up, the "Growing" tag gets its own line so it doesn't squeeze the crop's name. */
private const val STACKED_TAG_FONT_SCALE = 1.5f

/** One planting: crop and variety, where and when it grew, and the first line of its notes. */
@Composable
fun HistoryItemRow(item: HistoryItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.Large, vertical = Spacing.Medium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.Large),
    ) {
        CropIcon(item.cropName, item.variety, isPlanned = false, size = CropIconSize)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
            TitleLine(item)
            Text(
                text = metaLine(item),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            NotesLine(item.notesPreview)
        }
    }
}

@Composable
private fun TitleLine(item: HistoryItem) {
    val isGrowing = item.removedDate == null
    val isStacked = LocalDensity.current.fontScale >= STACKED_TAG_FONT_SCALE
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Text(
            text = item.cropName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.alignByBaseline(),
        )
        Text(
            text = item.variety.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).alignByBaseline(),
        )
        if (isGrowing && !isStacked) GrowingTag(item.isHarvesting, Modifier.alignByBaseline())
    }
    if (isGrowing && isStacked) GrowingTag(item.isHarvesting)
}

@Composable
private fun GrowingTag(isHarvesting: Boolean, modifier: Modifier = Modifier) {
    if (isHarvesting) {
        Tag(stringResource(R.string.history_harvesting), TagKind.Growing, modifier) { HarvestBasket() }
    } else {
        Tag(stringResource(R.string.history_growing), TagKind.Growing, modifier)
    }
}

/**
 * "Back fence · Since Aug 20 · 45 days", "Back fence · Planted today" (or "Sown today") on the day it went in, or
 * "Back fence · May 3 – Sep 18 · 138 days" once cleared ("Back fence · Dec 11 · Same day" if cleared that day).
 */
@Composable
private fun metaLine(item: HistoryItem): String {
    if (item.removedDate == null && item.daysInGround == 0) {
        val today = when (item.sowing) {
            Sowing.Sown -> R.string.history_meta_sown_today
            Sowing.Planted -> R.string.history_meta_planted_today
        }
        return stringResource(today, item.bedName)
    }
    val days = pluralStringResource(R.plurals.history_days, item.daysInGround, item.daysInGround)
    // The year header gives the planting year, so only a removal in another year needs one.
    val planted = item.plantedDate.toShortDate(withYear = false)
    val removed = item.removedDate
        ?: return stringResource(R.string.history_meta_growing, item.bedName, planted, days)
    if (removed == item.plantedDate) return stringResource(R.string.history_meta_same_day, item.bedName, planted)
    val removedText = removed.toShortDate(withYear = removed.year != item.plantedDate.year)
    return stringResource(R.string.history_meta_cleared, item.bedName, planted, removedText, days)
}

@Composable
private fun NotesLine(preview: String?) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = preview ?: stringResource(R.string.history_no_notes),
        style = MaterialTheme.typography.bodyMedium,
        color = if (preview == null) colors.onSurfaceVariant else colors.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Preview
@Composable
private fun HistoryItemRowPreview() {
    GardenTheme { HistoryItemRow(HistoryPreviewData.growing, onClick = {}) }
}
