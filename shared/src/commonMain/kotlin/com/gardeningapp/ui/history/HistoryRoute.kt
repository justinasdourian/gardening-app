package com.gardeningapp.ui.history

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
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.ui.components.BackHandler
import com.gardeningapp.ui.seeds.PacketSheetRoute

/**
 * The History tab: the list, or the details of the planting opened from it. [tabTaps] counts presses of the
 * History tab, each of which goes back to the list. [onEditPacket] opens a packet in the Edit form on the Seeds tab.
 */
@Composable
fun HistoryRoute(
    tabTaps: Int,
    onEditPacket: (packetId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.factory(LocalAppContainer.current)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshToday()
        onPauseOrDispose {}
    }
    var openedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openPacketId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openedAtTabTaps by rememberSaveable { mutableIntStateOf(0) }
    // Details opened before the last press of the History tab are closed.
    val plantingId = openedId.takeIf { openedAtTabTaps == tabTaps }
    BackHandler(isEnabled = plantingId != null) { openedId = null }
    // Keeps the list's scroll position and search text while details are open.
    val listState = rememberSaveableStateHolder()
    if (plantingId == null) {
        listState.SaveableStateProvider("list") {
            HistoryScreen(
                state = state,
                onQueryChange = viewModel::updateQuery,
                onFilter = viewModel::showGarden,
                onItemClick = {
                    openedId = it
                    openedAtTabTaps = tabTaps
                },
                modifier = modifier,
            )
        }
    } else {
        HistoryDetailsRoute(
            plantingId = plantingId,
            onBack = { openedId = null },
            onOpenPacket = { openPacketId = it },
            modifier = modifier,
        )
    }
    // Over the details, so back returns to the planting being read.
    openPacketId?.let { id ->
        PacketSheetRoute(
            packetId = id,
            onDismiss = { openPacketId = null },
            onDelete = {},
            onOpenPlanting = {
                openPacketId = null
                openedId = it
            },
            onEdit = {
                openPacketId = null
                onEditPacket(id)
            },
        )
    }
}
