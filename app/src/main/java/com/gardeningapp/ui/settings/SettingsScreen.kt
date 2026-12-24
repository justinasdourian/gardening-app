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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.UsualReminder
import com.gardeningapp.ui.components.MessageHost
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate

private val BackIcon = strokeIcon("SettingsBack", "M15 5l-7 7 7 7")

/** Settings: the list of pages, or the Reminders page, with whichever sheet or dialog [state] calls for. */
@Composable
fun SettingsScreen(state: SettingsUiState, callbacks: SettingsCallbacks, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            MessageHost(
                message = state.message,
                today = state.today,
                onDismiss = callbacks.onMessageDismiss,
                onUndo = callbacks.onUndo,
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            val title = if (state.page == SettingsPage.Main) R.string.settings else R.string.settings_reminders
            Header(stringResource(title), callbacks.onBack)
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.Medium),
            ) {
                if (!state.isLoaded) return@Column
                if (state.page == SettingsPage.Main) MainPage(state, callbacks) else RemindersPage(state, callbacks)
            }
        }
        state.sheet?.let { TimingSheet(it, callbacks) }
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
            Icon(BackIcon, contentDescription = stringResource(R.string.a11y_settings_back))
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
private fun MainPage(state: SettingsUiState, callbacks: SettingsCallbacks) {
    val notifications =
        if (state.isSwitchOn) R.string.settings_reminders_on else R.string.settings_reminders_off
    LinkRow(
        title = stringResource(R.string.settings_reminders),
        line = stringResource(notifications),
        onClick = callbacks.onOpenReminders,
    )
    Heading(stringResource(R.string.settings_animations))
    ToggleRow(
        title = stringResource(R.string.settings_harvest_basket),
        line = stringResource(R.string.settings_harvest_basket_line),
        isOn = state.isHarvestBasketOn,
        onToggle = callbacks.onToggleHarvestBasket,
    )
    val context = LocalContext.current
    val version = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    TextRow(
        title = stringResource(R.string.settings_about),
        line = stringResource(R.string.settings_version, version),
        modifier = Modifier.padding(top = Spacing.ExtraLarge),
    )
}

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
