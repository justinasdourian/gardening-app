package com.gardeningapp.ui.planting

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.gardeningapp.R
import com.gardeningapp.data.CropSuggestion
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val RowHeight = 48.dp
private val MenuShadow = 8.dp
private val MenuShape = RoundedCornerShape(14.dp)

/**
 * The crop field with a dropdown of crops used before, shown while the field has focus. Each row notes how many
 * packets of that crop are on hand. Tapping a row fills the field.
 */
@Composable
fun CropDropdownField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    suggestions: List<CropSuggestion>,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    var size by remember { mutableStateOf(IntSize.Zero) }
    Box(modifier = modifier.onSizeChanged { size = it }) {
        LabeledTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            placeholder = placeholder,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next,
            ),
            interactionSource = interactionSource,
            modifier = Modifier.fillMaxWidth(),
        )
        if (isFocused && suggestions.isNotEmpty()) {
            // Not focusable, so tapping a row never takes focus, and the keyboard, from the field.
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, size.height),
                properties = PopupProperties(focusable = false),
            ) {
                CropMenu(
                    suggestions,
                    onPick = onValueChange,
                    modifier = Modifier.width(
                        with(LocalDensity.current) {
                            size.width.toDp()
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun CropMenu(suggestions: List<CropSuggestion>, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.padding(top = Spacing.ExtraSmall),
        shape = MenuShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = MenuShadow,
    ) {
        Column(modifier = Modifier.padding(vertical = Spacing.Small)) {
            suggestions.forEach { suggestion ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = RowHeight)
                        .clickable { onPick(suggestion.name) }
                        .padding(horizontal = Spacing.Large),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = suggestion.name,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    if (suggestion.packetsOnHand > 0) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.form_crop_packets,
                                suggestion.packetsOnHand,
                                suggestion.packetsOnHand,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CropMenuPreview() {
    GardenTheme {
        CropMenu(listOf(CropSuggestion("Tomato", 2), CropSuggestion("Tomatillo", 0)), onPick = {})
    }
}
