package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderType
import com.gardeningapp.ui.components.HarvestBasket
import com.gardeningapp.ui.components.MainOutlinedButton
import com.gardeningapp.ui.harvests.lastHarvestDay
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

private const val STACKED_FONT_SCALE = 1.5f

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
    /** Its logged harvests, oldest first. */
    harvests: List<Harvest> = emptyList(),
    /** Whether Log harvest leads, rather than sitting with the text buttons. */
    isHarvestNear: Boolean = false,
    onLogHarvestClick: () -> Unit = {},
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
            DateLine(planting, harvests.lastOrNull()?.date, today)
            Text(
                text = areaSizeText(drawnArea),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            reminder?.let { TrayReminderRow(it, today, reminderCallbacks) }
            if (isHarvestNear) {
                Button(onClick = onLogHarvestClick, modifier = Modifier.fillMaxWidth().padding(top = Spacing.Medium)) {
                    Text(stringResource(R.string.harvest_log))
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.Small),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
            ) {
                if (!isHarvestNear && !planting.isPlanned) {
                    TextButton(onClick = onLogHarvestClick) { Text(stringResource(R.string.harvest_log)) }
                }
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

/** When it went in, or once she's picking, since when and the last time she logged. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DateLine(planting: Planting, lastHarvest: LocalDate?, today: LocalDate) {
    val style = MaterialTheme.typography.bodyMedium
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    val started = planting.harvestStartedDate
    if (started == null) {
        Text(plantingDateLine(planting, today), style = style, color = color)
        return
    }
    // At large text the two wrap onto their own lines, where a separator would dangle.
    val separator = if (LocalDensity.current.fontScale < STACKED_FONT_SCALE) "· " else ""
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        HarvestBasket()
        Text(stringResource(R.string.tray_harvesting_since, shortDate(started, today)), style = style, color = color)
        lastHarvest?.let {
            val last = stringResource(R.string.tray_last_harvest, lastHarvestDay(it, today))
            Text(separator + last, style = style, color = color)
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
    // Log harvest takes the place of Start harvest here.
    if (next.canFinish && reminder.type != ReminderType.Harvest) {
        val label = when (reminder.type) {
            ReminderType.Plant -> R.string.reminder_action_planted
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
