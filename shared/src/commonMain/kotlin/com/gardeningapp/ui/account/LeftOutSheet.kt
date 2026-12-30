package com.gardeningapp.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.online.LeftOutPlanting
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.details_planted_on
import com.gardeningapp.shared.resources.details_sown_on
import com.gardeningapp.shared.resources.dismiss
import com.gardeningapp.shared.resources.plantings_not_added_body
import com.gardeningapp.shared.resources.plantings_not_added_title
import com.gardeningapp.shared.resources.yard_summary_separator
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.toShortDate
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val IconSize = 44.dp

/** The plantings she added that didn't fit beside what the account holds, kept until she closes it. */
@Composable
internal fun LeftOutContent(plantings: List<LeftOutPlanting>, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val count = plantings.size
    SheetColumn(pluralStringResource(Res.plurals.plantings_not_added_title, count, count), modifier) {
        Text(
            pluralStringResource(Res.plurals.plantings_not_added_body, count),
            style = MaterialTheme.typography.bodyLarge,
        )
        plantings.forEach { LeftOutRow(it) }
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.dismiss)) }
    }
}

@Composable
private fun LeftOutRow(planting: LeftOutPlanting) {
    val date = planting.plantedDate.toShortDate(withYear = false)
    val how = if (planting.isSown) Res.string.details_sown_on else Res.string.details_planted_on
    val line = planting.bedName + stringResource(Res.string.yard_summary_separator) + stringResource(how, date)
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium), verticalAlignment = Alignment.CenterVertically) {
        CropIcon(planting.cropName, planting.variety, isPlanned = false, size = IconSize)
        Column {
            Text(
                listOfNotNull(planting.variety, planting.cropName).joinToString(" "),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                line,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LeftOutContentPreview() {
    val lettuce = LeftOutPlanting("Lettuce", "Buttercrunch", "Salad bed", LocalDate(2027, 7, 12), isSown = true)
    GardenTheme { LeftOutContent(listOf(lettuce), onClose = {}) }
}
