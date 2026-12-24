package com.gardeningapp.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.components.DetailRow
import com.gardeningapp.ui.components.toDisplayString
import com.gardeningapp.ui.harvests.harvestLength
import com.gardeningapp.ui.harvests.harvestSpan
import com.gardeningapp.ui.theme.GardenTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** "Harvesting since" or "Harvested", with how long, or nothing when she never picked from the planting. */
@Composable
fun HarvestRow(planting: Planting, today: LocalDate, modifier: Modifier = Modifier) {
    val start = planting.harvestStartedDate ?: return
    val end = planting.removedDate
    val days = start.daysUntil(end ?: today)
    DetailRow(
        label = stringResource(if (end == null) R.string.history_harvesting else R.string.history_harvested),
        value = if (end == null) {
            stringResource(R.string.history_since, start.toDisplayString())
        } else {
            harvestSpan(start, end)
        },
        modifier = modifier,
        subValue = harvestLength(days),
    )
}

@Preview(showBackground = true)
@Composable
private fun HarvestRowPreview() {
    GardenTheme {
        HarvestRow(
            HistoryPreviewData.entry.planting.copy(harvestStartedDate = LocalDate(2027, 7, 14)),
            today = LocalDate(2027, 10, 4),
        )
    }
}
