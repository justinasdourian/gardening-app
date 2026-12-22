package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderType
import com.gardeningapp.ui.components.MainOutlinedButton
import com.gardeningapp.ui.planting.PlantingPreviewData
import com.gardeningapp.ui.planting.areaSizeText
import com.gardeningapp.ui.planting.plantingDateLine
import com.gardeningapp.ui.reminders.ReminderCallbacks
import com.gardeningapp.ui.reminders.TrayReminder
import com.gardeningapp.ui.reminders.dayDate
import com.gardeningapp.ui.reminders.reminderTitle
import com.gardeningapp.ui.reminders.shortDate
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import java.time.LocalDate

/**
 * The tray over the map for the selected [planting]: what it is, when it went in, its size, and Details, Clear
 * (Cancel plan while it is planned) and Close. [drawnArea] is the planting's area as drawn on the map.
 */
@Composable
fun SelectedPlantingTray(
    planting: Planting,
    drawnArea: BedArea,
    today: LocalDate,
    onDetailsClick: () -> Unit,
    onClearClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
    reminder: TrayReminder? = null,
    reminderCallbacks: ReminderCallbacks = ReminderCallbacks.None,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Spacing.Small,
    ) {
        Column(modifier = Modifier.padding(Spacing.Large)) {
            Text(
                text = planting.variety?.let { "${planting.cropName} · $it" } ?: planting.cropName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = planting.harvestStartedDate
                    ?.let { stringResource(R.string.tray_harvesting_since, shortDate(it, today)) }
                    ?: plantingDateLine(planting, today),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = areaSizeText(drawnArea),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            reminder?.let { TrayReminderRow(it, today, reminderCallbacks) }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.Small),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
            ) {
                TextButton(onClick = onDetailsClick) { Text(stringResource(R.string.tray_details)) }
                TextButton(onClick = onClearClick) {
                    val label = if (planting.isPlanned) R.string.tray_cancel_plan else R.string.tray_clear
                    Text(stringResource(label))
                }
                TextButton(onClick = onCloseClick) { Text(stringResource(R.string.dismiss)) }
            }
        }
    }
}

/** The next reminder with a button to finish it, or the question about a plan whose day has passed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrayReminderRow(reminder: TrayReminder, today: LocalDate, callbacks: ReminderCallbacks) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.Small),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        when (reminder) {
            is TrayReminder.Ask -> {
                Text(
                    text = stringResource(R.string.reminder_plant_ask, dayDate(reminder.plannedDate, today)),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    MainOutlinedButton(
                        onClick = { callbacks.onPlantedOnPlan(reminder.reminderId, reminder.plannedDate) },
                    ) {
                        Text(stringResource(R.string.reminder_plant_yes))
                    }
                    TextButton(onClick = { callbacks.onAnotherDay(reminder.reminderId) }) {
                        Text(stringResource(R.string.reminder_plant_another_day))
                    }
                }
            }

            is TrayReminder.Next -> NextReminder(reminder, today, callbacks)
        }
    }
}

@Composable
private fun FlowRowScope.NextReminder(next: TrayReminder.Next, today: LocalDate, callbacks: ReminderCallbacks) {
    val reminder = next.row.reminder
    val date = next.row.date ?: return
    Text(
        text = stringResource(R.string.reminder_next, reminderTitle(reminder), dayDate(date, today)),
        style = MaterialTheme.typography.bodyLarge,
    )
    if (next.canFinish) {
        val label = when (reminder.type) {
            ReminderType.Plant -> R.string.reminder_action_planted
            ReminderType.Harvest -> R.string.reminder_start_harvest
            else -> R.string.done
        }
        MainOutlinedButton(onClick = { callbacks.onFinish(reminder.id) }) { Text(stringResource(label)) }
    }
}

@Preview
@Composable
private fun SelectedPlantingTrayPreview() {
    GardenTheme {
        SelectedPlantingTray(
            planting = PlantingPreviewData.garlic,
            drawnArea = PlantingPreviewData.garlic.area,
            today = PlantingPreviewData.today,
            onDetailsClick = {},
            onClearClick = {},
            onCloseClick = {},
        )
    }
}
