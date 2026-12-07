package com.gardeningapp.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.ui.theme.GardenTheme

/**
 * The app's outlined text field, one line unless [lineLimits] says otherwise. Its label always sits in the top
 * border, even when the field is empty, so labels never move or hide and fields side by side line up. See
 * "Field labels" in docs/decisions.md. [hint] sits under the field; [placeholder] shows inside it while it is empty.
 */
@Composable
fun LabeledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    hint: String? = null,
    isError: Boolean = false,
    readOnly: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
) {
    // Only the state-based field can keep its label up while empty, so mirror the hoisted value into it.
    val state = rememberTextFieldState(value)
    // Texts reported through onValueChange that haven't come back as [value] yet, oldest first.
    val pending = remember { ArrayDeque<String>() }
    val currentValue by rememberUpdatedState(value)
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    LaunchedEffect(value) {
        // What we sent can come back after more typing, so only outside changes, like a suggestion, replace the text.
        val echo = pending.indexOf(value)
        if (echo >= 0) {
            repeat(echo + 1) { pending.removeFirst() }
        } else {
            pending.clear()
            if (state.text.toString() != value) state.setTextAndPlaceCursorAtEnd(value)
        }
    }
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.collect {
            if (it != (pending.lastOrNull() ?: currentValue)) {
                pending.addLast(it)
                currentOnValueChange(it)
            }
        }
    }
    OutlinedTextField(
        state = state,
        modifier = modifier,
        readOnly = readOnly,
        textStyle = textStyle,
        labelPosition = TextFieldLabelPosition.Cutout(isAlwaysMinimized = true),
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = hint?.let { { Text(it) } },
        isError = isError,
        keyboardOptions = keyboardOptions,
        lineLimits = lineLimits,
        interactionSource = interactionSource,
    )
}

@Preview
@Composable
private fun LabeledTextFieldPreview() {
    GardenTheme {
        LabeledTextField(value = "", onValueChange = {}, label = "Crop", placeholder = "e.g. Tomato")
    }
}
