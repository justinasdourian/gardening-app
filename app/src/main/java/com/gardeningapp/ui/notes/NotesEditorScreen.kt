package com.gardeningapp.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import com.gardeningapp.ui.yard.YardIcons
import java.text.NumberFormat

/** The full-screen notes editor for one planting. Nothing is saved until Save is pressed. */
@Composable
fun NotesEditorScreen(
    state: NotesEditorUiState,
    onDraftChange: (String) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit,
    onKeepEditing: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).fillMaxSize()) {
            NotesEditorHeader(state, onSave = onSave, onClose = onClose)
            if (state.isLoaded) NotesEditorBody(state, onDraftChange, modifier = Modifier.weight(1f))
        }
    }
    if (state.isDiscardAsked) {
        DiscardNotesDialog(cropName = state.cropName, onKeepEditing = onKeepEditing, onDiscard = onDiscard)
    }
}

@Composable
private fun NotesEditorHeader(state: NotesEditorUiState, onSave: () -> Unit, onClose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.Small, end = Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall),
    ) {
        IconButton(onClick = onClose) {
            Icon(YardIcons.Close, contentDescription = stringResource(R.string.notes_close))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.notes_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = subtitle(state),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Button(onClick = onSave, enabled = state.isLoaded && !state.isSaving) {
            Text(stringResource(R.string.notes_save))
        }
    }
}

@Composable
private fun subtitle(state: NotesEditorUiState): String = state.variety
    ?.let { stringResource(R.string.notes_subtitle_with_variety, state.cropName, it, state.bedName) }
    ?: stringResource(R.string.notes_subtitle, state.cropName, state.bedName)

@Composable
private fun NotesEditorBody(state: NotesEditorUiState, onDraftChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Column(modifier = modifier.padding(Spacing.Large), verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        LabeledTextField(
            value = state.draft,
            onValueChange = onDraftChange,
            label = stringResource(R.string.notes_title),
            placeholder = stringResource(R.string.notes_placeholder),
            isError = state.errorRes != null,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
            ),
            lineLimits = TextFieldLineLimits.Default,
            modifier = Modifier.weight(1f).fillMaxWidth().focusRequester(focusRequester),
        )
        state.errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
            Text(
                text = stringResource(R.string.notes_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            if (state.isCounterShown) {
                val format = NumberFormat.getIntegerInstance()
                Text(
                    text = stringResource(
                        R.string.notes_counter,
                        format.format(state.characterCount),
                        format.format(GardenRepository.MAX_NOTES_LENGTH),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview
@Composable
private fun NotesEditorPreview() {
    GardenTheme {
        NotesEditorScreen(
            state = NotesEditorUiState(
                isLoaded = true,
                cropName = "Tomato",
                variety = "Sungold",
                bedName = "Back fence",
                draft = "Best tomato we grew. Split after heavy rain in August.",
            ),
            onDraftChange = {},
            onSave = {},
            onClose = {},
            onKeepEditing = {},
            onDiscard = {},
        )
    }
}
