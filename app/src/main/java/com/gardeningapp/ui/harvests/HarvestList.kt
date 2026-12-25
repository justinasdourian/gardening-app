package com.gardeningapp.ui.harvests

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.Harvest
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.harvest_edit
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.reminders.dayDate
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private val MinRowHeight = 48.dp
private val ChevronIcon = strokeIcon("Open", "M9 6l6 6-6 6")

/** [harvests] in the order given, each with its day and her words. A tap edits one. */
@Composable
fun HarvestList(harvests: List<Harvest>, today: LocalDate, onEdit: (Harvest) -> Unit, modifier: Modifier = Modifier) {
    val edit = stringResource(Res.string.harvest_edit)
    Column(modifier = modifier.fillMaxWidth()) {
        for (harvest in harvests) {
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClickLabel = edit, role = Role.Button) { onEdit(harvest) }
                    .heightIn(min = MinRowHeight)
                    .padding(vertical = Spacing.Small),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(dayDate(harvest.date, today), style = MaterialTheme.typography.bodyLarge)
                    harvest.details?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(ChevronIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HarvestListPreview() {
    GardenTheme {
        HarvestList(
            harvests = listOf(
                Harvest(2, 1, LocalDate(2026, 7, 18), "A big bowl. A few split after the rain."),
                Harvest(1, 1, LocalDate(2026, 7, 12), null),
            ),
            today = LocalDate(2026, 7, 20),
            onEdit = {},
        )
    }
}
