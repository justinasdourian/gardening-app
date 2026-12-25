package com.gardeningapp.ui.components

import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.form_minus
import com.gardeningapp.shared.resources.form_plus
import com.gardeningapp.ui.theme.GardenTheme
import org.jetbrains.compose.resources.stringResource

/**
 * A whole number with − and + buttons, drawn as an outlined field so it lines up with text and date
 * fields beside it. The value stays within [range].
 */
@Composable
fun StepperField(
    label: String,
    value: Int,
    range: IntRange,
    lessDescription: String,
    moreDescription: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LabeledTextField(
        value = value.toString(),
        onValueChange = {},
        label = label,
        readOnly = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
        leadingIcon = {
            IconButton(
                onClick = { onValueChange(value - 1) },
                enabled = value > range.first,
                modifier = Modifier.semantics { contentDescription = lessDescription },
            ) {
                Text(stringResource(Res.string.form_minus), style = MaterialTheme.typography.titleLarge)
            }
        },
        trailingIcon = {
            IconButton(
                onClick = { onValueChange(value + 1) },
                enabled = value < range.last,
                modifier = Modifier.semantics { contentDescription = moreDescription },
            ) {
                Text(stringResource(Res.string.form_plus), style = MaterialTheme.typography.titleLarge)
            }
        },
        modifier = modifier,
    )
}

@Preview
@Composable
private fun StepperFieldPreview() {
    GardenTheme {
        StepperField(
            label = "Plants",
            value = 3,
            range = 1..Int.MAX_VALUE,
            lessDescription = "Fewer plants",
            moreDescription = "More plants",
            onValueChange = {},
        )
    }
}
