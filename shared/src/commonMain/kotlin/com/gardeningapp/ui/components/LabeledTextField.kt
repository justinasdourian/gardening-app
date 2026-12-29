package com.gardeningapp.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme

/**
 * The app's text field, one line unless [lineLimits] says otherwise: a Husk well with its label above, outlined
 * in purple on white while typing. See "Field labels" in docs/decisions/screens.md. [hint] sits under the field;
 * [placeholder] shows inside it while it is empty. Without [isLabelVisible] the label is only read aloud, for a
 * field whose screen title already says what it is.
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
    isLabelVisible: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    interactionSource: MutableInteractionSource? = null,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    /** Runs on the keyboard's action key, before what the key does by itself. */
    onDone: (() -> Unit)? = null,
) {
    // Only the state-based field takes a label position, so mirror the hoisted value into it.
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
    // An iPhone leaves a field that was off screen at its old text size, so a new size builds the field anew. The one
    // being typed in is on screen and keeps its keyboard: it waits until she leaves it.
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by source.collectIsFocusedAsState()
    val fontScale = LocalDensity.current.fontScale
    val builtAt = remember { floatArrayOf(fontScale) }
    if (!isFocused) builtAt[0] = fontScale
    key(builtAt[0]) {
        OutlinedTextField(
            state = state,
            modifier = modifier,
            readOnly = readOnly,
            textStyle = textStyle,
            labelPosition = TextFieldLabelPosition.Above(),
            label = {
                // Hidden by size, so the text stays part of the field for TalkBack.
                val labelModifier = if (isLabelVisible) Modifier else Modifier.height(0.dp)
                Text(label, modifier = labelModifier, style = MaterialTheme.typography.labelMedium)
            },
            shape = MaterialTheme.shapes.small,
            colors = fieldColors(readOnly),
            placeholder = placeholder?.let { { Text(it) } },
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            supportingText = hint?.let { { Text(it) } },
            isError = isError,
            keyboardOptions = keyboardOptions,
            lineLimits = lineLimits,
            interactionSource = source,
            onKeyboardAction = onDone?.let { done ->
                KeyboardActionHandler { performDefaultAction ->
                    done()
                    performDefaultAction()
                }
            },
        )
    }
}

/** A read-only field, such as a date, is never being typed in, so it keeps its resting look when focused. */
@Composable
private fun fieldColors(readOnly: Boolean): TextFieldColors {
    val colors = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = if (readOnly) colors.surfaceContainer else colors.surface,
        unfocusedContainerColor = colors.surfaceContainer,
        errorContainerColor = colors.surface,
        focusedBorderColor = if (readOnly) Color.Transparent else colors.primary,
        unfocusedBorderColor = Color.Transparent,
        focusedLabelColor = colors.onSurface,
        unfocusedLabelColor = colors.onSurface,
        focusedPlaceholderColor = GardenTheme.colors.placeholder,
        unfocusedPlaceholderColor = GardenTheme.colors.placeholder,
        errorPlaceholderColor = GardenTheme.colors.placeholder,
    )
}

@Preview
@Composable
private fun LabeledTextFieldPreview() {
    GardenTheme {
        LabeledTextField(value = "", onValueChange = {}, label = "Crop", placeholder = "e.g. Tomato")
    }
}
