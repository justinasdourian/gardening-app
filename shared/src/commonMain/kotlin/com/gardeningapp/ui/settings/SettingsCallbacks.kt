package com.gardeningapp.ui.settings

import com.gardeningapp.data.ReminderType
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.ZoneCallbacks

/** Everything a tap in Settings can do. */
data class SettingsCallbacks(
    val onBack: () -> Unit,
    val onOpenReminders: () -> Unit,
    val onToggleNotifications: () -> Unit,
    val onToggleHarvestBasket: (Boolean) -> Unit,
    val onToggleType: (ReminderType, Boolean) -> Unit,
    val onEditType: (ReminderType) -> Unit,
    val onEditSaved: (savedId: Long) -> Unit,
    val onChange: ((TimingForm) -> TimingForm) -> Unit,
    val onCloseSheet: () -> Unit,
    val onSave: () -> Unit,
    val onAskReset: () -> Unit,
    val onConfirmReset: () -> Unit,
    val onAskDelete: () -> Unit,
    val onConfirmDelete: () -> Unit,
    val onDismissDialog: () -> Unit,
    val onMessageDismiss: (Message) -> Unit,
    val onUndo: (Message) -> Unit,
    val onOpenTiming: () -> Unit,
    val onOpenAnimations: () -> Unit,
    val onToggleSuggestions: (Boolean) -> Unit,
    val onOpenGardens: () -> Unit = {},
    val onOpenAccount: () -> Unit = {},
    val onCreateAccount: () -> Unit = {},
    val onSignIn: () -> Unit = {},
    val onTryAgain: () -> Unit = {},
    val onSignOut: () -> Unit = {},
    val onDeleteAccount: () -> Unit = {},
    val onEditZone: () -> Unit,
    val zone: ZoneCallbacks,
) {
    companion object {
        val None = SettingsCallbacks(
            onBack = {},
            onOpenReminders = {},
            onToggleNotifications = {},
            onToggleHarvestBasket = {},
            onToggleType = { _, _ -> },
            onEditType = {},
            onEditSaved = {},
            onChange = {},
            onCloseSheet = {},
            onSave = {},
            onAskReset = {},
            onConfirmReset = {},
            onAskDelete = {},
            onConfirmDelete = {},
            onDismissDialog = {},
            onMessageDismiss = {},
            onUndo = {},
            onOpenTiming = {},
            onOpenAnimations = {},
            onToggleSuggestions = {},
            onEditZone = {},
            zone = ZoneCallbacks.None,
        )
    }
}
