package com.gardeningapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_reminder_fewer_days
import com.gardeningapp.shared.resources.a11y_reminder_more_days
import com.gardeningapp.shared.resources.form_minus
import com.gardeningapp.shared.resources.form_plus
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val FieldWidth = 88.dp
private const val MAX_DIGITS = 3

/**
 * A number of days with − and + buttons around a field she can type in. [days] is null when there is none yet.
 * [unit] is read after the number, such as "days".
 *
 * The field keeps exactly what she types. A number of at least [min] goes to [onType] as she types it. Anything
 * lower, or nothing, stays in the field and makes [onValidChange] false, so the caller can turn Save off. Leaving
 * the field or tapping Done raises a low number to [min], and puts the last [days] back in an empty one.
 */
@Composable
fun DaysStepper(
    label: String,
    days: Int?,
    onLess: () -> Unit,
    onMore: () -> Unit,
    onType: (Int) -> Unit,
    modifier: Modifier = Modifier,
    unit: String? = null,
    min: Int = 1,
    onValidChange: (Boolean) -> Unit = {},
) {
    // What is in the field while it differs from [days]. A new [days], from typing or anything else, replaces it.
    var typed by remember(days) { mutableStateOf<String?>(null) }
    var isFocused by remember { mutableStateOf(false) }
    val isValid = typed?.let { (it.toIntOrNull() ?: -1) >= min } ?: true
    val reportValid by rememberUpdatedState(onValidChange)
    LaunchedEffect(isValid) { reportValid(isValid) }
    // A stepper that goes away, such as a closed Repeat, mustn't leave Save off.
    DisposableEffect(Unit) { onDispose { reportValid(true) } }
    val commit = {
        val number = typed?.toIntOrNull()
        typed = null
        if (number != null && number < min) onType(min)
    }
    val fewer = stringResource(Res.string.a11y_reminder_fewer_days)
    val more = stringResource(Res.string.a11y_reminder_more_days)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            val less = {
                typed = null
                onLess()
            }
            IconButton(onClick = less, modifier = Modifier.semantics { contentDescription = fewer }) {
                Text(stringResource(Res.string.form_minus), style = MaterialTheme.typography.titleLarge)
            }
            LabeledTextField(
                value = typed ?: days?.toString().orEmpty(),
                onValueChange = { text ->
                    val digits = text.filter(Char::isDigit).take(MAX_DIGITS)
                    typed = digits
                    digits.toIntOrNull()?.takeIf { it >= min }?.let(onType)
                },
                label = label,
                isLabelVisible = false,
                modifier = Modifier.width(FieldWidth).onFocusChanged {
                    if (isFocused && !it.isFocused) commit()
                    isFocused = it.isFocused
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                onDone = commit,
            )
            val add = {
                typed = null
                onMore()
            }
            IconButton(onClick = add, modifier = Modifier.semantics { contentDescription = more }) {
                Text(stringResource(Res.string.form_plus), style = MaterialTheme.typography.titleLarge)
            }
            unit?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DaysStepperPreview() {
    GardenTheme { DaysStepper(label = "Days after sowing", days = 21, onLess = {}, onMore = {}, onType = {}) }
}
