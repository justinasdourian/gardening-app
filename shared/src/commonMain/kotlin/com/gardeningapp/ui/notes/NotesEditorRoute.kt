package com.gardeningapp.ui.notes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.ui.components.SystemBarIcons
import com.gardeningapp.ui.components.fullScreenDialogProperties
import kotlin.uuid.Uuid

/**
 * Shows the notes editor for [plantingId] as a full-screen window above whatever is open, and calls [onClose]
 * when it is closed. Save, close and back all save, and so does leaving the app.
 */
@Composable
fun NotesEditorRoute(plantingId: Long, onClose: () -> Unit, modifier: Modifier = Modifier) {
    // Each opening gets its own view model: the activity keeps view models by key, so a fixed key would hand
    // back the previous draft. The key is saved, so a rotation keeps the draft.
    val openingKey = rememberSaveable { Uuid.random().toString() }
    val viewModel: NotesEditorViewModel = viewModel(
        key = "notes-$plantingId-$openingKey",
        factory = NotesEditorViewModel.factory(LocalAppContainer.current, plantingId),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(state.isFinished) {
        if (state.isFinished) currentOnClose()
    }
    LifecycleStartEffect(viewModel) {
        onStopOrDispose { viewModel.saveDraft() }
    }
    Dialog(
        onDismissRequest = viewModel::close,
        properties = fullScreenDialogProperties(),
    ) {
        SystemBarIcons()
        NotesEditorScreen(
            state = state,
            onDraftChange = viewModel::updateDraft,
            onClose = viewModel::close,
            modifier = modifier,
        )
    }
}
