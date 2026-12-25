package com.gardeningapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val PickerHeight = 40.dp
private val PickerShape = RoundedCornerShape(24.dp)
private val OptionShape = RoundedCornerShape(20.dp)
private val PickerPadding = 4.dp

/** From this font scale up the four options wrap to two rows, so the words never shrink or clip. */
private const val WRAP_FROM_FONT_SCALE = 1.5f
private const val WRAPPED_PER_ROW = 2

/** Full, Some, Low or Empty as one choice. See "Seed amounts" in docs/decisions/design.md. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeedAmountPicker(selected: SeedAmount, onSelect: (SeedAmount) -> Unit, modifier: Modifier = Modifier) {
    val isWrapped = LocalDensity.current.fontScale >= WRAP_FROM_FONT_SCALE
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer, PickerShape)
            .padding(PickerPadding)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(PickerPadding),
        verticalArrangement = Arrangement.spacedBy(PickerPadding),
        maxItemsInEachRow = if (isWrapped) WRAPPED_PER_ROW else SeedAmount.entries.size,
    ) {
        SeedAmount.entries.forEach { amount ->
            val isSelected = amount == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = PickerHeight)
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent, OptionShape)
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(amount) })
                    .padding(Spacing.Small),
            ) {
                Text(
                    text = stringResource(amount.labelRes),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
            }
        }
    }
}

@Preview
@Composable
private fun SeedAmountPickerPreview() {
    GardenTheme { SeedAmountPicker(selected = SeedAmount.Some, onSelect = {}) }
}
