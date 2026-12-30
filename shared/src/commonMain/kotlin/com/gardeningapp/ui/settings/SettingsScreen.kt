package com.gardeningapp.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.UsualReminder
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_settings_back
import com.gardeningapp.shared.resources.reminder_save
import com.gardeningapp.shared.resources.settings
import com.gardeningapp.shared.resources.settings_about
import com.gardeningapp.shared.resources.settings_account
import com.gardeningapp.shared.resources.settings_animations
import com.gardeningapp.shared.resources.settings_gardens
import com.gardeningapp.shared.resources.settings_off
import com.gardeningapp.shared.resources.settings_on
import com.gardeningapp.shared.resources.settings_reminders
import com.gardeningapp.shared.resources.settings_reminders_off
import com.gardeningapp.shared.resources.settings_reminders_on
import com.gardeningapp.shared.resources.settings_suggestions
import com.gardeningapp.shared.resources.settings_version
import com.gardeningapp.shared.resources.settings_zone
import com.gardeningapp.ui.account.AccountUiState
import com.gardeningapp.ui.components.ChevronLeft
import com.gardeningapp.ui.components.MessageHost
import com.gardeningapp.ui.components.ZoneSheet
import com.gardeningapp.ui.components.appVersion
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Settings: the list of pages, or the Reminders page, with whichever sheet or dialog [state] calls for. */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    callbacks: SettingsCallbacks,
    modifier: Modifier = Modifier,
    account: AccountUiState = AccountUiState(),
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            MessageHost(
                message = state.message ?: account.message,
                today = state.today,
                onDismiss = callbacks.onMessageDismiss,
                onUndo = callbacks.onUndo,
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            val title = when (state.page) {
                SettingsPage.Main -> Res.string.settings
                SettingsPage.Reminders -> Res.string.settings_reminders
                SettingsPage.Timing -> Res.string.settings_suggestions
                SettingsPage.Animations -> Res.string.settings_animations
                SettingsPage.Account -> Res.string.settings_account
            }
            Header(stringResource(title), callbacks.onBack)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.Medium),
            ) {
                if (!state.isLoaded) return@Column
                when (state.page) {
                    SettingsPage.Main -> MainPage(state, account, callbacks)
                    SettingsPage.Reminders -> RemindersPage(state, callbacks)
                    SettingsPage.Timing -> TimingPage(state, callbacks)
                    SettingsPage.Animations -> AnimationsPage(state, callbacks)
                    SettingsPage.Account -> AccountPage(account, callbacks)
                }
            }
        }
        state.sheet?.let { TimingSheet(it, callbacks) }
        state.zoneForm?.let {
            ZoneSheet(
                title = stringResource(Res.string.settings_zone),
                buttonText = stringResource(Res.string.reminder_save),
                form = it,
                callbacks = callbacks.zone,
            )
        }
        SettingsDialogs(state.dialog, callbacks)
    }
}

@Composable
private fun Header(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.padding(start = Spacing.Small, end = Spacing.Large, top = Spacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(ChevronLeft, contentDescription = stringResource(Res.string.a11y_settings_back))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
    }
}

@Composable
private fun MainPage(state: SettingsUiState, account: AccountUiState, callbacks: SettingsCallbacks) {
    AccountRow(account, state.gardenNames.size, callbacks)
    val notifications =
        if (state.isSwitchOn) Res.string.settings_reminders_on else Res.string.settings_reminders_off
    LinkRow(
        title = stringResource(Res.string.settings_reminders),
        line = stringResource(notifications),
        onClick = callbacks.onOpenReminders,
    )
    LinkRow(
        title = stringResource(Res.string.settings_suggestions),
        line = onOff(state.isSuggestionsOn),
        onClick = callbacks.onOpenTiming,
    )
    LinkRow(
        title = stringResource(Res.string.settings_animations),
        line = onOff(state.isHarvestBasketOn),
        onClick = callbacks.onOpenAnimations,
    )
    // Before anything needs a garden there is none to name.
    if (state.gardenNames.isNotEmpty()) {
        LinkRow(
            title = stringResource(Res.string.settings_gardens),
            line = state.gardenNames.joinToString(", "),
            onClick = callbacks.onOpenGardens,
        )
    }
    val version = appVersion()
    TextRow(
        title = stringResource(Res.string.settings_about),
        line = stringResource(Res.string.settings_version, version),
    )
}

@Composable
private fun onOff(isOn: Boolean): String = stringResource(if (isOn) Res.string.settings_on else Res.string.settings_off)

@Preview
@Composable
private fun SettingsScreenPreview() {
    GardenTheme {
        SettingsScreen(
            state = SettingsUiState(today = LocalDate(2026, 7, 11), isLoaded = true),
            callbacks = SettingsCallbacks.None,
        )
    }
}

@Preview
@Composable
private fun TimingSettingsScreenPreview() {
    GardenTheme {
        SettingsScreen(
            state = SettingsUiState(
                today = LocalDate(2026, 7, 11),
                page = SettingsPage.Timing,
                zipCode = "37206",
                zone = "7b",
            ),
            callbacks = SettingsCallbacks.None,
        )
    }
}

@Preview
@Composable
private fun AnimationsSettingsScreenPreview() {
    GardenTheme {
        SettingsScreen(
            state = SettingsUiState(today = LocalDate(2026, 7, 11), page = SettingsPage.Animations),
            callbacks = SettingsCallbacks.None,
        )
    }
}

@Preview
@Composable
private fun RemindersSettingsScreenPreview() {
    GardenTheme {
        SettingsScreen(
            state = SettingsUiState(
                today = LocalDate(2026, 7, 11),
                page = SettingsPage.Reminders,
                isLoaded = true,
                usual = ReminderType.entries
                    .filter { it != ReminderType.Custom }
                    .associateWith { UsualReminder.default(it) },
            ),
            callbacks = SettingsCallbacks.None,
        )
    }
}
