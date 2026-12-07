package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val ActionMinWidth = 72.dp

/** The text column's least width at normal text size. It grows with the text. */
private val TextMinWidth = 120.dp

/** The tray for the bed being edited: its name, size and crops, with Rotate and Rename. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BedEditTray(
    bed: Bed,
    counts: BedCounts,
    onRotateClick: () -> Unit,
    onRenameClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = Spacing.ExtraSmall,
    ) {
        // Large text leaves no room beside the actions, so they drop below it.
        FlowRow(
            modifier = Modifier.padding(
                start = Spacing.Large,
                top = Spacing.Medium,
                end = Spacing.Small,
                bottom = Spacing.Small,
            ),
            horizontalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall, Alignment.End),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).widthIn(min = TextMinWidth * LocalDensity.current.fontScale)) {
                Text(
                    text = bed.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = trayDetails(bed, counts),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
                TrayAction(YardIcons.Rotate, stringResource(R.string.tray_rotate), onRotateClick)
                TrayAction(YardIcons.Rename, stringResource(R.string.tray_rename), onRenameClick)
                TrayAction(
                    YardIcons.Delete,
                    stringResource(R.string.tray_remove),
                    onRemoveClick,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun TrayAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.widthIn(min = ActionMinWidth),
        contentPadding = PaddingValues(horizontal = Spacing.Small, vertical = Spacing.Small),
        colors = ButtonDefaults.textButtonColors(contentColor = color),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null)
            Text(text = label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
        }
    }
}

/** "4 × 8 ft · 7 planted · 1 planned", or "4 × 8 ft · Empty". */
@Composable
private fun trayDetails(bed: Bed, counts: BedCounts): String {
    val size = stringResource(R.string.tray_size, bed.columnCount, bed.rowCount)
    val crops = if (counts.isEmpty) {
        stringResource(R.string.tray_empty)
    } else {
        pluralStringResource(R.plurals.tray_planted, counts.planted, counts.planted) +
            if (counts.planned > 0) {
                stringResource(R.string.yard_summary_separator) +
                    pluralStringResource(R.plurals.yard_planned_count, counts.planned, counts.planned)
            } else {
                ""
            }
    }
    return listOf(size, crops).joinToString(stringResource(R.string.yard_summary_separator))
}

@Preview
@Composable
private fun BedEditTrayPreview() {
    GardenTheme {
        BedEditTray(
            bed = YardPreviewData.beds.first(),
            counts = BedCounts(planted = 6, planned = 1),
            onRotateClick = {},
            onRenameClick = {},
            onRemoveClick = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
