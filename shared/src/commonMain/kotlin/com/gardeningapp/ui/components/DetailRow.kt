package com.gardeningapp.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme

// Fits "Planting on" on one line below the font scale at which labels move above their values.
private val LabelColumnWidth = 128.dp
private const val STACKED_FONT_SCALE = 1.5f

/**
 * One fact about a planting: [label] in a column, then [value] with an optional line under it. At large font
 * sizes the label sits above the value, so neither is squeezed.
 */
@Composable
fun DetailRow(label: String, value: String, modifier: Modifier = Modifier, subValue: String? = null) {
    if (LocalDensity.current.fontScale >= STACKED_FONT_SCALE) {
        Column(modifier = modifier) {
            Label(label)
            Value(value, subValue)
        }
    } else {
        Row(modifier = modifier) {
            Label(label, Modifier.width(LabelColumnWidth))
            Column { Value(value, subValue) }
        }
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun ColumnScope.Value(value: String, subValue: String?) {
    Text(text = value, style = MaterialTheme.typography.bodyLarge)
    subValue?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview
@Composable
private fun DetailRowPreview() {
    GardenTheme { DetailRow(label = "Planted", value = "Oct 20, 2026", subValue = "46 days ago") }
}
