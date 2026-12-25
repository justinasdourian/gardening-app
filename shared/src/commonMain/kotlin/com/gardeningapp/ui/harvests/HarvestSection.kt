package com.gardeningapp.ui.harvests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.plusDays
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.harvest_heading
import com.gardeningapp.shared.resources.harvest_log
import com.gardeningapp.shared.resources.harvest_show_all
import com.gardeningapp.ui.components.outdentTextButton
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** How many harvests show before "Show all". */
private const val SHOWN = 3

/** A planting's details' Harvests: Log harvest and the latest ones. [harvests] are oldest first. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HarvestSection(
    plantingId: Long,
    harvests: List<Harvest>,
    today: LocalDate,
    onLog: () -> Unit,
    onEdit: (Harvest) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isShowingAll by rememberSaveable(plantingId) { mutableStateOf(false) }
    val newestFirst = harvests.asReversed()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.harvest_heading),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            TextButton(onClick = onLog) { Text(stringResource(Res.string.harvest_log)) }
        }
        if (harvests.isNotEmpty()) {
            HarvestList(if (isShowingAll) newestFirst else newestFirst.take(SHOWN), today, onEdit)
        }
        if (harvests.size > SHOWN && !isShowingAll) {
            TextButton(onClick = { isShowingAll = true }, modifier = Modifier.outdentTextButton()) {
                Text(pluralStringResource(Res.plurals.harvest_show_all, harvests.size, harvests.size))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HarvestSectionPreview() {
    GardenTheme {
        val day = LocalDate(2026, 7, 6)
        HarvestSection(
            plantingId = 1,
            harvests = (0L..4L).map { Harvest(it + 1, 1, day.plusDays(it * 2), null) },
            today = day.plusDays(14),
            onLog = {},
            onEdit = {},
        )
    }
}
