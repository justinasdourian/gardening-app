package com.gardeningapp.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
 * History tab, each of which goes back to the list.
 */
@Composable
fun HistoryRoute(
    tabTaps: Int,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }
    var openPlantingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var seenTabTaps by rememberSaveable { mutableIntStateOf(tabTaps) }
    LaunchedEffect(tabTaps) {
        if (tabTaps != seenTabTaps) openPlantingId = null
        seenTabTaps = tabTaps
    }
    BackHandler(enabled = openPlantingId != null) { openPlantingId = null }
    // Keeps the list's scroll position and search text while details are open.
    val listState = rememberSaveableStateHolder()
    val plantingId = openPlantingId
    if (plantingId == null) {
        listState.SaveableStateProvider("list") {
            HistoryScreen(
                state = state,
                onQueryChange = viewModel::updateQuery,
                onItemClick = { openPlantingId = it },
                modifier = modifier,
            )
        }
    } else {
        HistoryDetailsRoute(plantingId, state.today, onBack = { openPlantingId = null }, modifier = modifier)
    }
}
