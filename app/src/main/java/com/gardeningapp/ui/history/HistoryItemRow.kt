package com.gardeningapp.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.ui.planting.CropTile
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val TileSize = 40.dp
private val TileCornerRadius = 10.dp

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
        CropTile(
            cropName = item.cropName,
            tint = GardenTheme.colors.cropTint(item.cropId),
            isPlanned = false,
            cornerRadius = TileCornerRadius,
            modifier = Modifier.size(TileSize),
        )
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
    val title = item.variety
        ?.let { stringResource(R.string.history_title_with_variety, item.cropName, it) }
        ?: item.cropName
    val isGrowing = item.removedDate == null
    val isStacked = LocalDensity.current.fontScale >= STACKED_TAG_FONT_SCALE
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (isGrowing && !isStacked) GrowingTag()
    }
    if (isGrowing && isStacked) GrowingTag()
}

@Composable
private fun GrowingTag() {
    Text(
        text = stringResource(R.string.history_growing),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
            .padding(horizontal = Spacing.Small, vertical = Spacing.ExtraSmall),
    )
}

/** "Back fence · Since Aug 20 · 45 days", or "Back fence · May 3 – Sep 18 · 138 days" once cleared. */
@Composable
private fun metaLine(item: HistoryItem): String {
    val days = pluralStringResource(R.plurals.history_days, item.daysInGround, item.daysInGround)
    // The year header gives the planting year, so only a removal in another year needs one.
    val planted = item.plantedDate.toShortDate(withYear = false)
    val removed = item.removedDate
        ?: return stringResource(R.string.history_meta_growing, item.bedName, planted, days)
    val removedText = removed.toShortDate(withYear = removed.year != item.plantedDate.year)
    return stringResource(R.string.history_meta_cleared, item.bedName, planted, removedText, days)
}

@Composable
private fun NotesLine(preview: String?) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = preview ?: stringResource(R.string.history_no_notes),
        style = MaterialTheme.typography.bodyMedium,
        fontStyle = if (preview == null) FontStyle.Italic else FontStyle.Normal,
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
