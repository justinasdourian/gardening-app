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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing

private val FieldWidth = 88.dp
private const val MAX_DIGITS = 3

/**
 * A number of days with − and + buttons around a field she can type in. [days] is null when there is none yet.
 * [unit] is read after the number, such as "days".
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
) {
    val fewer = stringResource(R.string.a11y_reminder_fewer_days)
    val more = stringResource(R.string.a11y_reminder_more_days)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onLess, modifier = Modifier.semantics { contentDescription = fewer }) {
                Text(stringResource(R.string.form_minus), style = MaterialTheme.typography.titleLarge)
            }
            LabeledTextField(
                value = days?.toString().orEmpty(),
                onValueChange = { text -> text.filter(Char::isDigit).take(MAX_DIGITS).toIntOrNull()?.let(onType) },
                label = label,
                isLabelVisible = false,
                modifier = Modifier.width(FieldWidth),
                textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            IconButton(onClick = onMore, modifier = Modifier.semantics { contentDescription = more }) {
                Text(stringResource(R.string.form_plus), style = MaterialTheme.typography.titleLarge)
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
