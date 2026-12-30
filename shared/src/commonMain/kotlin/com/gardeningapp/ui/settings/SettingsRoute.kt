package com.gardeningapp.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gardeningapp.LocalAppContainer
import com.gardeningapp.ui.account.AccountViewModel
import com.gardeningapp.ui.components.BackHandler
import com.gardeningapp.ui.components.ZoneCallbacks

/** Settings, wired to its view model. [onClose] goes back to the tab it was opened from. */
@Composable
fun SettingsRoute(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenGardens: () -> Unit = {},
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(LocalAppContainer.current)),
    account: AccountViewModel = viewModel(factory = AccountViewModel.factory(LocalAppContainer.current)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accountState by account.uiState.collectAsStateWithLifecycle()
    val openPhoneSettings = LocalAppContainer.current.notificationPermissions.rememberOpenSettings(viewModel::refresh)
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    val back = {
        if (state.page != SettingsPage.Main) {
            viewModel.show(SettingsPage.Main)
        } else {
            viewModel.leave()
            onClose()
        }
    }
    // The Account page has nothing to show once she is signed out.
    LaunchedEffect(accountState.isSignedIn) {
        if (!accountState.isSignedIn && state.page == SettingsPage.Account) viewModel.show(SettingsPage.Main)
    }
    BackHandler(onBack = back)
    SettingsScreen(
        state = state,
        callbacks = SettingsCallbacks(
            onBack = back,
            onOpenReminders = { viewModel.show(SettingsPage.Reminders) },
            onToggleNotifications = {
                if (state.isBlocked) {
                    openPhoneSettings()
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
            onMessageDismiss = {
                viewModel.dismissMessage(it)
                account.dismissMessage(it)
            },
            onUndo = viewModel::undo,
            onOpenTiming = { viewModel.show(SettingsPage.Timing) },
            onOpenAnimations = { viewModel.show(SettingsPage.Animations) },
            onToggleSuggestions = viewModel::setSuggestionsOn,
            onOpenGardens = onOpenGardens,
            onOpenAccount = { viewModel.show(SettingsPage.Account) },
            onCreateAccount = account::offerFromSettings,
            onSignIn = account::signIn,
            onTryAgain = account::tryAgain,
            onSignOut = account::askSignOut,
            onDeleteAccount = account::askDelete,
            onEditZone = { viewModel.zoneEditor.open() },
            zone = ZoneCallbacks(
                onZipChange = viewModel.zoneEditor::changeZip,
                onPickerOpen = viewModel.zoneEditor::openPicker,
                onPick = viewModel.zoneEditor::pick,
                onPickerClose = viewModel.zoneEditor::closePicker,
                onSave = { viewModel.zoneEditor.save() },
                onDismiss = viewModel.zoneEditor::close,
            ),
        ),
        modifier = modifier,
        account = accountState,
    )
}
