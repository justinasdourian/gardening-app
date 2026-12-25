package com.gardeningapp.ui.components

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.gardeningapp.data.CropSuggestion
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.form_crop_packets
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource

private val RowHeight = 48.dp
private val MenuShadow = 8.dp
private val MenuShape = RoundedCornerShape(14.dp)

/** Rows shown before the list scrolls. The half row says there's more. */
private const val VISIBLE_ROWS = 5.5f
private const val VISIBLE_ROWS_LARGE_FONT = 3.5f

/** A font scale from here up is large, where rows are tall and the keyboard leaves room for fewer. */
private const val LARGE_FONT_SCALE = 1.5f

internal const val CROP_LIST_TAG = "cropList"

/**
 * The crop field with a list of crops used before, shown while the field has focus. Each row notes how many
 * packets of that crop are on hand. The list scrolls, and tapping a row fills the field.
 */
@Composable
fun CropDropdownField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    suggestions: List<CropSuggestion>,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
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
            modifier = fieldModifier.fillMaxWidth(),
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
    var rowPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val rows = if (density.fontScale >= LARGE_FONT_SCALE) VISIBLE_ROWS_LARGE_FONT else VISIBLE_ROWS
    val row = with(density) { rowPx.toDp() }.coerceAtLeast(RowHeight)
    Surface(
        modifier = modifier.padding(top = Spacing.ExtraSmall),
        shape = MenuShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = MenuShadow,
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = row * rows + Spacing.Small)
                .testTag(CROP_LIST_TAG)
                .verticalScroll(rememberScrollState())
                .padding(vertical = Spacing.Small),
        ) {
            suggestions.forEachIndexed { index, suggestion ->
                CropRow(
                    suggestion,
                    onPick = { onPick(suggestion.name) },
                    modifier = if (index == 0) Modifier.onSizeChanged { rowPx = it.height } else Modifier,
                )
            }
        }
    }
}

@Composable
private fun CropRow(suggestion: CropSuggestion, onPick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowHeight)
            .clickable(onClick = onPick)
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
                    Res.plurals.form_crop_packets,
                    suggestion.packetsOnHand,
                    suggestion.packetsOnHand.toWholeNumber(),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
