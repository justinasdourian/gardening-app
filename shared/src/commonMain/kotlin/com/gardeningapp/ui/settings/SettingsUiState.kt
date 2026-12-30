package com.gardeningapp.ui.settings

import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SavedReminder
import com.gardeningapp.data.UsualReminder
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.ZoneFormState
import kotlinx.datetime.LocalDate

enum class SettingsPage { Main, Reminders, Timing, Animations, Account }

sealed interface SettingsDialog {
    data object None : SettingsDialog

    data object Reset : SettingsDialog

    data class DeleteCustom(val savedId: Long, val title: String) : SettingsDialog
}

data class SettingsUiState(
    val today: LocalDate,
    val page: SettingsPage = SettingsPage.Main,
    /** False until her settings are read, so switches never flash the defaults. */
    val isLoaded: Boolean = false,
    /** Her switch. The phone can still block notifications: see [isBlocked]. */
    val isNotifying: Boolean = true,
    val isBlocked: Boolean = false,
    /** Whether logging a harvest plays the basket. */
    val isHarvestBasketOn: Boolean = true,
    /** Whether Suggest timing is offered. */
    val isSuggestionsOn: Boolean = true,
    val zipCode: String? = null,
    /** Such as "7b", or null when not set. */
    val zone: String? = null,
    /** The Your zone sheet, or null while it is closed. */
    val zoneForm: ZoneFormState? = null,
    val usual: Map<ReminderType, UsualReminder> = emptyMap(),
    val saved: List<SavedReminder> = emptyList(),
    /** How many plantings keep a reminder of a type she added herself, which stays on while the type is off. */
    val keptCounts: Map<ReminderType, Int> = emptyMap(),
    val sheet: TimingForm? = null,
    val dialog: SettingsDialog = SettingsDialog.None,
    val message: Message? = null,
    /** Every garden's name, oldest first. */
    val gardenNames: List<String> = emptyList(),
) {
    /** Whether the Notifications switch reads on. */
    val isSwitchOn: Boolean get() = isNotifying && !isBlocked

    val isChanged: Boolean get() = usual.values.any { it != UsualReminder.default(it.type) }
}
