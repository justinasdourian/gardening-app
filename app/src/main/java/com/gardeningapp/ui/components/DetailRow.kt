package com.gardeningapp.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

// Fits "Planting on" on one line at large font sizes.
private val LabelColumnWidth = 128.dp

/**
 * One fact about a planting: [label] in a column, then [value] with an optional line under it. A label too long
 * for the column at large font sizes pushes its value right.
 */
@Composable
fun DetailRow(label: String, value: String, modifier: Modifier = Modifier, subValue: String? = null) {
    Row(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = LabelColumnWidth).padding(end = Spacing.Small),
        )
        Column {
            Text(text = value, style = MaterialTheme.typography.bodyLarge)
            subValue?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview
@Composable
private fun DetailRowPreview() {
    GardenTheme { DetailRow(label = "Planted", value = "Oct 20, 2026", subValue = "46 days ago") }
}
