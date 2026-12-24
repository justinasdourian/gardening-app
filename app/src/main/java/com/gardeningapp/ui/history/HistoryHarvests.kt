package com.gardeningapp.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.Harvest
import com.gardeningapp.ui.harvests.HarvestList
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate

/** Every harvest of a planting, newest first, each open to editing. [harvests] are oldest first. */
@Composable
fun HistoryHarvests(
    harvests: List<Harvest>,
    today: LocalDate,
    onEdit: (Harvest) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        Text(
            text = stringResource(R.string.harvest_heading),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        HarvestList(harvests.asReversed(), today, onEdit)
    }
}

@Preview(showBackground = true)
@Composable
private fun HistoryHarvestsPreview() {
    GardenTheme {
        HistoryHarvests(
            harvests = listOf(Harvest(1, 1, LocalDate(2027, 7, 14), "A big bowl.")),
            today = LocalDate(2027, 10, 4),
            onEdit = {},
        )
    }
}
