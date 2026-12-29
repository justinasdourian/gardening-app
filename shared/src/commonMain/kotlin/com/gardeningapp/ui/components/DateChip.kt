package com.gardeningapp.ui.components

import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme

private val OutlineWidth = 1.5.dp
private val SelectedOutlineWidth = 2.dp

/** A quick pick of a date, such as Tomorrow. */
@Composable
fun DateChip(label: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = { Text(label, fontWeight = if (isSelected) FontWeight.SemiBold else null) },
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            labelColor = colors.onSurface,
            selectedContainerColor = GardenTheme.colors.editHeader,
            selectedLabelColor = colors.onSurface,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = isSelected,
            borderColor = colors.primary,
            selectedBorderColor = colors.primary,
            borderWidth = OutlineWidth,
            selectedBorderWidth = SelectedOutlineWidth,
        ),
    )
}

@Preview(showBackground = true)
@Composable
private fun DateChipPreview() {
    GardenTheme { DateChip(label = "Saturday", isSelected = true, onClick = {}) }
}
