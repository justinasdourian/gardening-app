package com.gardeningapp.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.notes_close
import com.gardeningapp.shared.resources.notes_counter
import com.gardeningapp.shared.resources.notes_hint
import com.gardeningapp.shared.resources.notes_placeholder
import com.gardeningapp.shared.resources.notes_save
import com.gardeningapp.shared.resources.notes_subtitle
import com.gardeningapp.shared.resources.notes_subtitle_with_variety
import com.gardeningapp.shared.resources.notes_title
import com.gardeningapp.ui.components.LabeledTextField
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import com.gardeningapp.ui.yard.YardIcons
import org.jetbrains.compose.resources.stringResource

/**
 * Below this height, at normal text, the field has no room left over to fill, so it gets a height of its own and
 * the body scrolls. A field given less than it needs closes the app, as with a keyboard on a sideways phone.
 */
private val ShortBodyHeight = 200.dp
private val ShortFieldHeight = 120.dp

/** The full-screen notes editor for one planting. Save and close do the same thing: save, then leave. */
@Composable
fun NotesEditorScreen(
    state: NotesEditorUiState,
    onDraftChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing).fillMaxSize()) {
            NotesEditorHeader(state, onClose = onClose)
            if (state.isLoaded) NotesEditorBody(state, onDraftChange, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun NotesEditorHeader(state: NotesEditorUiState, onClose: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = Spacing.Small, end = Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall),
    ) {
        IconButton(onClick = onClose) {
            Icon(YardIcons.Close, contentDescription = stringResource(Res.string.notes_close))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(Res.string.notes_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                text = subtitle(state),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Button(onClick = onClose, enabled = state.isLoaded) {
            Text(stringResource(Res.string.notes_save))
        }
    }
}

@Composable
private fun subtitle(state: NotesEditorUiState): String = state.variety
    ?.let { stringResource(Res.string.notes_subtitle_with_variety, state.cropName, it, state.bedName) }
    ?: stringResource(Res.string.notes_subtitle, state.cropName, state.bedName)

@Composable
private fun NotesEditorBody(state: NotesEditorUiState, onDraftChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    BoxWithConstraints(modifier = modifier) {
        val isShort = maxHeight < ShortBodyHeight * LocalDensity.current.fontScale
        val scroll = rememberScrollState()
        // The field fills what shows, so a new height, as after turning the phone, starts from its first line.
        LaunchedEffect(maxHeight) {
            withFrameNanos {}
            scroll.scrollTo(0)
        }
        Column(
            modifier = (if (isShort) Modifier.verticalScroll(scroll) else Modifier).padding(Spacing.Large),
            verticalArrangement = Arrangement.spacedBy(Spacing.Small),
        ) {
            // Scrolling, the field still fills what shows, so a note keeps its first line when there is room for it.
            val fieldHeight = if (isShort) {
                Modifier.height(maxOf(ShortFieldHeight, this@BoxWithConstraints.maxHeight - Spacing.Large * 2))
            } else {
                Modifier.weight(1f)
            }
            LabeledTextField(
                value = state.draft,
                onValueChange = onDraftChange,
                label = stringResource(Res.string.notes_title),
                placeholder = stringResource(Res.string.notes_placeholder),
                isLabelVisible = false,
                isError = state.errorRes != null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                ),
                lineLimits = TextFieldLineLimits.Default,
                modifier = fieldHeight.fillMaxWidth().focusRequester(focusRequester),
            )
            state.errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                Text(
                    text = stringResource(Res.string.notes_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (state.isCounterShown) {
                    Text(
                        text = stringResource(
                            Res.string.notes_counter,
                            state.characterCount.toWholeNumber(),
                            GardenRepository.MAX_NOTES_LENGTH.toWholeNumber(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
            onClose = {},
        )
    }
}
