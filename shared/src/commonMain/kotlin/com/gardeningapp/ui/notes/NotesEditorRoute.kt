package com.gardeningapp.ui.notes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.util.UUID

/**
 * Shows the notes editor for [plantingId] as a full-screen window above whatever is open, and calls [onClose]
 * when it is closed. Save, close and back all save, and so does leaving the app.
 */
@Composable
fun NotesEditorRoute(plantingId: Long, onClose: () -> Unit, modifier: Modifier = Modifier) {
    // Each opening gets its own view model: the activity keeps view models by key, so a fixed key would hand
    // back the previous draft. The key is saved, so a rotation keeps the draft.
    val openingKey = rememberSaveable { UUID.randomUUID().toString() }
    val viewModel: NotesEditorViewModel = viewModel(
        key = "notes-$plantingId-$openingKey",
        factory = NotesEditorViewModel.factory(plantingId),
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
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        LightSystemBars()
        NotesEditorScreen(
            state = state,
            onDraftChange = viewModel::updateDraft,
            onClose = viewModel::close,
            modifier = modifier,
        )
    }
}

/** A dialog window doesn't inherit the activity's system bar style, so keep its icons dark on the light screen. */
@Composable
private fun LightSystemBars() {
    val view = LocalView.current
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = true
        controller.isAppearanceLightNavigationBars = true
    }
}
