package com.gardeningapp.ui.planting

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.DayRange
import com.gardeningapp.data.GrowingInfo
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReadyDate
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.ui.components.Tag
import com.gardeningapp.ui.components.TagKind
import com.gardeningapp.ui.components.relativeDay
import com.gardeningapp.ui.components.tidyMeasurement
import com.gardeningapp.ui.components.toShortDate
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.LocalDate

private val CardBorder = 1.5.dp

/**
 * What the packet a planting came from says: when it estimates the crop will be ready, then spacing, depth and days
 * to sprout. The date is always worded as the packet's estimate, never as "ready to harvest".
 */
@Composable
fun PacketEstimateCard(planting: Planting, packet: SeedPacket, today: LocalDate, modifier: Modifier = Modifier) {
    val growing = packet.growing
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(BorderStroke(CardBorder, MaterialTheme.colorScheme.surfaceContainer), MaterialTheme.shapes.medium)
            .padding(Spacing.Large),
        verticalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        val name = listOfNotNull(packet.year, packet.variety ?: packet.cropName).joinToString(" ")
        SmallText(stringResource(R.string.details_from_packet, name))
        ReadyDate.estimate(planting.plantedDate, growing.daysToMaturity)?.let { ready ->
            ReadyLine(ready, planting, today)
            SmallText(basisLine(checkNotNull(growing.daysToMaturity)))
        }
        val facts = growingFacts(growing)
        if (facts.isNotEmpty()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
            Text(facts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SmallText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** The date or dates, with a countdown to the first one until it arrives. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadyLine(ready: ReadyDate, planting: Planting, today: LocalDate) {
    val isPlanned = planting.isPlanned(today)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.Medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall),
    ) {
        Text(
            text = readyText(ready, planting.plantedDate, isPlanned, today),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        if (!isPlanned && today <= ready.first) Tag(relativeDay(ready.first, today), TagKind.Growing)
    }
}

@Composable
private fun readyText(ready: ReadyDate, planted: LocalDate, isPlanned: Boolean, today: LocalDate): String {
    // A year is only said when it isn't this one, and once for a range that ends in the same year. The spaces
    // inside a date don't break, so large text wraps between dates rather than through one.
    fun LocalDate.short(isYearSaid: Boolean = year != today.year) = toShortDate(isYearSaid).replace(' ', '\u00A0')
    val isYearSharedWithLast = ready.isRange && ready.first.year == ready.last.year
    val first = ready.first.short(isYearSaid = ready.first.year != today.year && !isYearSharedWithLast)
    val last = ready.last.short()
    val isPast = !isPlanned && today > ready.last
    return when {
        isPlanned && ready.isRange ->
            stringResource(R.string.details_ready_range_planned, first, last, planted.short())

        isPlanned -> stringResource(R.string.details_ready_planned, first, planted.short())

        isPast && ready.isRange -> stringResource(R.string.details_ready_range_past, first, last)

        isPast -> stringResource(R.string.details_ready_past, first)

        ready.isRange -> stringResource(R.string.details_ready_range, first, last)

        else -> stringResource(R.string.details_ready_around, first)
    }
}

@Composable
private fun basisLine(days: DayRange): String =
    pluralStringResource(R.plurals.details_ready_basis, days.max, days.format())

@Composable
private fun growingFacts(growing: GrowingInfo): List<String> = listOfNotNull(
    growing.spacing?.let { stringResource(R.string.details_spacing, tidyMeasurement(it)) },
    growing.plantingDepth?.let { stringResource(R.string.details_depth, tidyMeasurement(it)) },
    growing.daysToEmerge?.let { pluralStringResource(R.plurals.details_sprouts, it.max, it.format()) },
)

@Preview(showBackground = true)
@Composable
private fun PacketEstimateCardPreview() {
    GardenTheme {
        PacketEstimateCard(PlantingPreviewData.garlic, PlantingPreviewData.garlicPacket, PlantingPreviewData.today)
    }
}
