package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.BedArea
import com.gardeningapp.ui.planting.areaSizeText
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

/** The tray while a new planting is being placed: its bed and size ([area] as drawn on the map), Cancel and Next. */
@Composable
fun NewPlantingTray(
    bedName: String,
    area: BedArea,
    onCancelClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Spacing.Small,
    ) {
        Column(modifier = Modifier.padding(Spacing.Large)) {
            Text(
                text = stringResource(R.string.new_planting_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.form_subtitle, bedName, areaSizeText(area)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.Small),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Small, Alignment.End),
            ) {
                TextButton(onClick = onCancelClick) { Text(stringResource(R.string.cancel)) }
                Button(onClick = onNextClick) { Text(stringResource(R.string.new_planting_next)) }
            }
        }
    }
}

@Preview
@Composable
private fun NewPlantingTrayPreview() {
    GardenTheme {
        NewPlantingTray(bedName = "Bed 2", area = BedArea.foot(0, 0), onCancelClick = {}, onNextClick = {})
    }
}
