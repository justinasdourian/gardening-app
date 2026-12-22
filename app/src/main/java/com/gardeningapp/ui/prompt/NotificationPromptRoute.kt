package com.gardeningapp.ui.prompt

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Asks to turn notifications on once [isDue], if she hasn't been asked before. */
@Composable
fun NotificationPromptRoute(
    isDue: Boolean,
    modifier: Modifier = Modifier,
    viewModel: NotificationPromptViewModel = viewModel(factory = NotificationPromptViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.answer()
    }
    if (!isDue || !state.isNeeded) return
    NotificationPromptSheet(
        onTurnOn = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                request.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onDismiss = viewModel::answer,
        modifier = modifier,
    )
}
