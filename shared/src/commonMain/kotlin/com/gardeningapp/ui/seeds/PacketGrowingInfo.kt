package com.gardeningapp.ui.seeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.DayRange
import com.gardeningapp.data.GrowingInfo
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.packet_form_days_to_emerge
import com.gardeningapp.shared.resources.packet_form_days_to_maturity
import com.gardeningapp.shared.resources.packet_form_depth
import com.gardeningapp.shared.resources.packet_form_growing_title
import com.gardeningapp.shared.resources.packet_form_spacing
import com.gardeningapp.shared.resources.packet_sheet_growing_none
import com.gardeningapp.shared.resources.packet_sheet_growing_none_read_only
import com.gardeningapp.ui.components.tidyMeasurement
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val ValueMaxWidth = 180.dp

/** A packet's growing info as rows, or a line saying how to add it. */
@Composable
internal fun PacketGrowingInfo(growing: GrowingInfo, modifier: Modifier = Modifier, isReadOnly: Boolean = false) {
    if (growing.isEmpty) {
        Text(
            text = stringResource(
                if (isReadOnly) {
                    Res.string.packet_sheet_growing_none_read_only
                } else {
                    Res.string.packet_sheet_growing_none
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier,
        )
        return
    }
    val rows = listOf(
        Res.string.packet_form_days_to_maturity to growing.daysToMaturity?.format(),
        Res.string.packet_form_days_to_emerge to growing.daysToEmerge?.format(),
        Res.string.packet_form_depth to growing.plantingDepth?.let(::tidyMeasurement),
        Res.string.packet_form_spacing to growing.spacing?.let(::tidyMeasurement),
    )
    Column(modifier = modifier) {
        Text(
            text = stringResource(Res.string.packet_form_growing_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
        rows.forEach { (label, value) -> if (value != null) GrowingRow(stringResource(label), value) }
    }
}

@Composable
private fun GrowingRow(label: String, value: String) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = Spacing.Small),
            horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // The label has whatever the value leaves.
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = ValueMaxWidth),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
    }
}

@Preview(showBackground = true)
@Composable
private fun PacketGrowingInfoPreview() {
    GardenTheme {
        PacketGrowingInfo(GrowingInfo(DayRange(80), DayRange(7, 14), "¼ in", "24–36 in"))
    }
}
