package com.gardeningapp.ui.prompt

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.LocalAppContainer

/** Asks to turn notifications on once [isDue], if she hasn't been asked before. */
@Composable
fun NotificationPromptRoute(
    isDue: Boolean,
    modifier: Modifier = Modifier,
    viewModel: NotificationPromptViewModel =
        viewModel(factory = NotificationPromptViewModel.factory(LocalAppContainer.current)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val request = LocalAppContainer.current.notificationPermissions.rememberRequest { viewModel.answer() }
    if (!isDue || !state.isNeeded) return
    NotificationPromptSheet(
        onTurnOn = request,
        onDismiss = viewModel::answer,
        modifier = modifier,
    )
}
