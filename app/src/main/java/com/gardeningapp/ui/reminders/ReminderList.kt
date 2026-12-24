package com.gardeningapp.ui.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.gardeningapp.R
import com.gardeningapp.data.LastTime
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderType
import com.gardeningapp.ui.components.SwitchRow
import com.gardeningapp.ui.theme.Spacing
import kotlinx.datetime.LocalDate

/**
 * A planting's reminders with Add and the notification switch. [lastTimes] are shown once, right after planting.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReminderList(
    planting: Planting,
    rows: List<ReminderRow>,
    lastTimes: Map<ReminderType, LastTime>,
    today: LocalDate,
    callbacks: ReminderCallbacks,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.Small)) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.tray_reminders_heading),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            val add = stringResource(R.string.a11y_tray_reminders_add)
            TextButton(
                onClick = { callbacks.onAdd(planting.id) },
                modifier = Modifier.semantics { contentDescription = add },
            ) {
                Text(stringResource(R.string.tray_reminders_add))
            }
        }
        lastTimes.forEach { (type, lastTime) -> LastTimeLine(type, lastTime) }
        rows.forEach { row ->
            LineButton(
                label = reminderTitle(row.reminder),
                value = rowWhen(row, planting, today),
                onClick = { callbacks.onOpen(row.reminder.id) },
            )
        }
        SwitchRow(
            label = stringResource(R.string.tray_notify_planting),
            isOn = planting.isNotifying,
            onChange = { callbacks.onNotifyChange(planting.id, it) },
        )
    }
}
