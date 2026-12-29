package com.gardeningapp.ui.seeds

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.DayRange
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.packet_form_days_error
import com.gardeningapp.shared.resources.packet_form_days_to_emerge
import com.gardeningapp.shared.resources.packet_form_days_to_emerge_hint
import com.gardeningapp.shared.resources.packet_form_days_to_maturity
import com.gardeningapp.shared.resources.packet_form_days_to_maturity_hint
import com.gardeningapp.shared.resources.packet_form_depth
import com.gardeningapp.shared.resources.packet_form_depth_hint
import com.gardeningapp.shared.resources.packet_form_growing_body
import com.gardeningapp.shared.resources.packet_form_growing_title
import com.gardeningapp.shared.resources.packet_form_spacing
import com.gardeningapp.shared.resources.packet_form_spacing_hint
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** From this font scale up each pair stacks, as Year and Seeds in packet do. */
private const val STACK_FROM_FONT_SCALE = 1.5f

/** The optional growing-info section of the packet form. */
@Composable
fun GrowingInfoFields(
    text: GrowingText,
    isMaturityInvalid: Boolean,
    isEmergeInvalid: Boolean,
    onChange: (GrowingField, String) -> Unit,
    modifier: Modifier = Modifier,
    added: GrowingText? = null,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        Column(modifier = Modifier.padding(start = Spacing.ExtraSmall)) {
            Text(
                text = stringResource(Res.string.packet_form_growing_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(Res.string.packet_form_growing_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val maturity: @Composable (Modifier) -> Unit = {
            DaysField(
                value = text.daysToMaturity,
                label = stringResource(Res.string.packet_form_days_to_maturity),
                placeholder = stringResource(Res.string.packet_form_days_to_maturity_hint),
                isError = isMaturityInvalid,
                onValueChange = { typed -> onChange(GrowingField.DaysToMaturity, typed) },
                trailingIcon = addedTag(text.daysToMaturity, added?.daysToMaturity),
                modifier = it,
            )
        }
        val emerge: @Composable (Modifier) -> Unit = {
            DaysField(
                value = text.daysToEmerge,
                label = stringResource(Res.string.packet_form_days_to_emerge),
                placeholder = stringResource(Res.string.packet_form_days_to_emerge_hint),
                isError = isEmergeInvalid,
                onValueChange = { typed -> onChange(GrowingField.DaysToEmerge, typed) },
                trailingIcon = addedTag(text.daysToEmerge, added?.daysToEmerge),
                modifier = it,
            )
        }
        val depth: @Composable (Modifier) -> Unit = {
            LabeledTextField(
                value = text.plantingDepth,
                onValueChange = { typed -> onChange(GrowingField.PlantingDepth, typed) },
                label = stringResource(Res.string.packet_form_depth),
                placeholder = stringResource(Res.string.packet_form_depth_hint),
                trailingIcon = addedTag(text.plantingDepth, added?.plantingDepth),
                modifier = it,
            )
        }
        val spacing: @Composable (Modifier) -> Unit = {
            LabeledTextField(
                value = text.spacing,
                onValueChange = { typed -> onChange(GrowingField.Spacing, typed) },
                label = stringResource(Res.string.packet_form_spacing),
                placeholder = stringResource(Res.string.packet_form_spacing_hint),
                trailingIcon = addedTag(text.spacing, added?.spacing),
                modifier = it,
            )
        }
        if (LocalDensity.current.fontScale >= STACK_FROM_FONT_SCALE) {
            maturity(Modifier.fillMaxWidth())
            emerge(Modifier.fillMaxWidth())
            depth(Modifier.fillMaxWidth())
            spacing(Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
                maturity(Modifier.weight(1f))
                emerge(Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
                depth(Modifier.weight(1f))
                spacing(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DaysField(
    value: String,
    label: String,
    placeholder: String,
    isError: Boolean,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    LabeledTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        hint = if (isError) {
            stringResource(Res.string.packet_form_days_error, DayRange.DAYS.first, DayRange.DAYS.last)
        } else {
            null
        },
        isError = isError,
        trailingIcon = trailingIcon,
        // The phone pad has the dash a range needs; the number pad often doesn't.
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun GrowingInfoFieldsPreview() {
    GardenTheme {
        GrowingInfoFields(
            text = GrowingText(daysToMaturity = "80", daysToEmerge = "14-7", spacing = "24–36 in"),
            isMaturityInvalid = false,
            isEmergeInvalid = true,
            onChange = { _, _ -> },
        )
    }
}
