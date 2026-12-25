package com.gardeningapp.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.notifications.NotificationPermission
import com.gardeningapp.ui.components.BackHandler

/** Settings, wired to its view model. [onClose] goes back to the tab it was opened from. */
@Composable
fun SettingsRoute(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    val back = {
        if (state.page == SettingsPage.Reminders) {
            viewModel.show(SettingsPage.Main)
        } else {
            viewModel.leave()
            onClose()
        }
    }
    BackHandler(onBack = back)
    SettingsScreen(
        state = state,
        callbacks = SettingsCallbacks(
            onBack = back,
            onOpenReminders = { viewModel.show(SettingsPage.Reminders) },
            onToggleNotifications = {
                if (state.isBlocked) {
                    context.startActivity(NotificationPermission.settingsIntent(context))
                } else {
                    viewModel.setNotifying(!state.isNotifying)
                }
            },
            onToggleHarvestBasket = viewModel::setHarvestBasketOn,
            onToggleType = viewModel::setTypeOn,
            onEditType = viewModel::edit,
            onEditSaved = viewModel::editSaved,
            onChange = viewModel::change,
            onCloseSheet = viewModel::closeSheet,
            onSave = viewModel::save,
            onAskReset = viewModel::askReset,
            onConfirmReset = viewModel::confirmReset,
            onAskDelete = viewModel::askDeleteSaved,
            onConfirmDelete = viewModel::confirmDeleteSaved,
            onDismissDialog = viewModel::dismissDialog,
            onMessageDismiss = viewModel::dismissMessage,
            onUndo = viewModel::undo,
        ),
        modifier = modifier,
    )
}
