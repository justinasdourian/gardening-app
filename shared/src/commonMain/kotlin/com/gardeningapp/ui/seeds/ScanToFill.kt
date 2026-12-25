package com.gardeningapp.ui.seeds

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.packet_form_added
import com.gardeningapp.shared.resources.packet_form_added_description
import com.gardeningapp.shared.resources.packet_form_scan_filled_blanks
import com.gardeningapp.shared.resources.packet_form_scan_filled_none
import com.gardeningapp.shared.resources.packet_form_scan_to_fill
import com.gardeningapp.shared.resources.packet_form_scan_to_fill_body
import com.gardeningapp.ui.components.ScanIcon
import com.gardeningapp.ui.components.Tag
import com.gardeningapp.ui.components.TagKind
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val CheckIcon = strokeIcon("Done", "M5 12.5l4.5 4.5L19 7.5")
private val ChevronIcon = strokeIcon("Open", "M9 6l6 6-6 6")
private val RowOutline = 1.5.dp

/** Edit packet's way to fill its blank fields from photos. */
@Composable
internal fun ScanToFillRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(RowOutline, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            modifier = Modifier.padding(Spacing.Medium),
        ) {
            Icon(ScanIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.packet_form_scan_to_fill),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(Res.string.packet_form_scan_to_fill_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(ChevronIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** What Scan to fill did: how many blank fields it filled. */
@Composable
internal fun ScanFilledLine(count: Int, modifier: Modifier = Modifier) {
    val colors = GardenTheme.colors
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.growingTag,
        contentColor = colors.onGrowingTag,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
            modifier = Modifier.padding(Spacing.Medium),
        ) {
            Icon(CheckIcon, contentDescription = null)
            Text(
                text = if (count == 0) {
                    stringResource(Res.string.packet_form_scan_filled_none)
                } else {
                    pluralStringResource(Res.plurals.packet_form_scan_filled_blanks, count, count)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** The "Added" tag for a field Scan to fill put [added] in, while it still holds it. Null otherwise. */
@Composable
internal fun addedTag(value: String, added: String?): (@Composable () -> Unit)? {
    if (added.isNullOrEmpty() || value != added) return null
    val description = stringResource(Res.string.packet_form_added_description)
    return {
        Tag(
            text = stringResource(Res.string.packet_form_added),
            kind = TagKind.Growing,
            modifier = Modifier.padding(end = Spacing.Small).clearAndSetSemantics { contentDescription = description },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ScanToFillRowPreview() {
    GardenTheme { ScanToFillRow(onClick = {}) }
}
