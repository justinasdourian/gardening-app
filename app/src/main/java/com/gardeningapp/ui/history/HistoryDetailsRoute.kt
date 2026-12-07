package com.gardeningapp.ui.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.ui.notes.NotesEditorRoute

/** One planting's details wired to its view model, with the notes editor over them when it is open. */
@Composable
fun HistoryDetailsRoute(
    plantingId: Long,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryDetailsViewModel = viewModel(
        key = "history-details-$plantingId",
        factory = HistoryDetailsViewModel.factory(plantingId),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }
    var isEditingNotes by rememberSaveable { mutableStateOf(false) }
    val currentOnBack by rememberUpdatedState(onBack)
    val isGone = state.isLoaded && state.entry == null
    LaunchedEffect(isGone) {
        if (isGone) currentOnBack()
    }
    HistoryDetailsScreen(
        entry = state.entry,
        today = state.today,
        onBack = onBack,
        onNotesClick = { isEditingNotes = true },
        modifier = modifier,
    )
    if (isEditingNotes) {
        NotesEditorRoute(plantingId = plantingId, onClose = { isEditingNotes = false })
    }
}
