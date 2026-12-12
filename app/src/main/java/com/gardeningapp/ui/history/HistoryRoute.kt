package com.gardeningapp.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * The History tab: the list, or the details of the planting opened from it. [tabTaps] counts presses of the
 * History tab, each of which goes back to the list. [onOpenPacket] opens a packet's sheet on the Seeds tab.
 */
@Composable
fun HistoryRoute(
    tabTaps: Int,
    onOpenPacket: (packetId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }
    var openedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openedAtTabTaps by rememberSaveable { mutableIntStateOf(0) }
    // Details opened before the last press of the History tab are closed.
    val plantingId = openedId.takeIf { openedAtTabTaps == tabTaps }
    BackHandler(enabled = plantingId != null) { openedId = null }
    // Keeps the list's scroll position and search text while details are open.
    val listState = rememberSaveableStateHolder()
    if (plantingId == null) {
        listState.SaveableStateProvider("list") {
            HistoryScreen(
                state = state,
                onQueryChange = viewModel::updateQuery,
                onItemClick = {
                    openedId = it
                    openedAtTabTaps = tabTaps
                },
                modifier = modifier,
            )
        }
    } else {
        HistoryDetailsRoute(plantingId, onBack = { openedId = null }, onOpenPacket = onOpenPacket, modifier = modifier)
    }
}
