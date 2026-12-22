package com.gardeningapp.ui.settings

import android.text.format.DateFormat
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.gardeningapp.R
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SavedReminder
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.UsualReminder
import com.gardeningapp.notifications.NotificationPlan
import com.gardeningapp.ui.reminders.daysAfterPlanting
import com.gardeningapp.ui.reminders.everyInline
import com.gardeningapp.ui.reminders.labelRes
import com.gardeningapp.ui.theme.Spacing
import java.time.format.DateTimeFormatter

/** The Notifications switch, the usual reminders and her own list. */
@Composable
internal fun ColumnScope.RemindersPage(state: SettingsUiState, callbacks: SettingsCallbacks) {
    val label = stringResource(R.string.settings_notifications)
    SwitchedRow(
        title = label,
        line = notificationsLine(state),
        isOn = state.isSwitchOn,
        switchLabel = label,
        onClick = callbacks.onToggleNotifications,
        onToggle = { callbacks.onToggleNotifications() },
    )
    Heading(stringResource(R.string.settings_usual_heading))
    state.usual.values.forEach { usual -> UsualRow(usual, state.keptCounts[usual.type] ?: 0, callbacks) }
    if (state.isChanged) {
        TextButton(onClick = callbacks.onAskReset) { Text(stringResource(R.string.settings_reset)) }
    }
    if (state.saved.isNotEmpty()) {
        Heading(stringResource(R.string.reminder_yours))
        state.saved.forEach { saved ->
            LinkRow(title = saved.title, line = savedLine(saved), onClick = { callbacks.onEditSaved(saved.id) })
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = Spacing.ExtraLarge, bottom = Spacing.Small).semantics { heading() },
    )
}

@Composable
private fun UsualRow(usual: UsualReminder, kept: Int, callbacks: SettingsCallbacks) {
    val name = stringResource(usual.type.labelRes)
    SwitchedRow(
        title = name,
        line = usualLine(usual, kept),
        isOn = usual.isOn,
        switchLabel = stringResource(R.string.a11y_settings_reminder_switch, name),
        onClick = { callbacks.onEditType(usual.type) },
        onToggle = { callbacks.onToggleType(usual.type, it) },
    )
}

@Composable
private fun notificationsLine(state: SettingsUiState): String = when {
    state.isBlocked -> stringResource(R.string.settings_notifications_blocked)
    !state.isNotifying -> stringResource(R.string.settings_notifications_off)
    else -> stringResource(R.string.settings_notifications_on, notificationTime())
}

/** 10 AM as the phone writes times. */
@Composable
private fun notificationTime(): String {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val skeleton = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"
    val pattern = DateFormat.getBestDateTimePattern(locale, skeleton)
    return NotificationPlan.TIME.format(DateTimeFormatter.ofPattern(pattern, locale))
}

@Composable
private fun usualLine(usual: UsualReminder, kept: Int): String {
    val days = usual.days
    return when {
        usual.type == ReminderType.Plant -> when {
            !usual.isOn -> stringResource(R.string.settings_plant_line_off)
            days == 0 -> stringResource(R.string.settings_plant_line_day)
            else -> pluralStringResource(R.plurals.settings_plant_line_before, days, days)
        }

        !usual.isOn -> if (kept > 0) {
            pluralStringResource(R.plurals.settings_on_for, kept, kept)
        } else {
            stringResource(R.string.settings_off_all)
        }

        usual.type == ReminderType.Harvest -> if (days == 0) {
            stringResource(R.string.settings_harvest_line_day)
        } else {
            pluralStringResource(R.plurals.settings_harvest_line_before, days, days)
        }

        else -> timing(days, if (usual.type == ReminderType.Thin) Sowing.Sown else Sowing.Planted, usual.everyDays)
    }
}

@Composable
private fun savedLine(saved: SavedReminder): String = timing(saved.days, Sowing.Planted, saved.everyDays)

/** "28 days after planting, then every 2 weeks". */
@Composable
private fun timing(days: Int, sowing: Sowing, everyDays: Int?): String {
    val first = daysAfterPlanting(days, sowing)
    return everyDays?.let { stringResource(R.string.settings_line_then, first, everyInline(it)) } ?: first
}
