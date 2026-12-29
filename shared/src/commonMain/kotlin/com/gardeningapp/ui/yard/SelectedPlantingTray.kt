package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.dismiss
import com.gardeningapp.shared.resources.done
import com.gardeningapp.shared.resources.harvest_log
import com.gardeningapp.shared.resources.reminder_action_planted
import com.gardeningapp.shared.resources.reminder_next
import com.gardeningapp.shared.resources.reminder_plant_another_day
import com.gardeningapp.shared.resources.reminder_plant_ask
import com.gardeningapp.shared.resources.reminder_plant_yes
import com.gardeningapp.shared.resources.suggestion_ask
import com.gardeningapp.shared.resources.suggestion_no_harvest_date
import com.gardeningapp.shared.resources.tray_cancel_plan
import com.gardeningapp.shared.resources.tray_clear
import com.gardeningapp.shared.resources.tray_details
import com.gardeningapp.shared.resources.tray_harvesting_since
import com.gardeningapp.shared.resources.tray_last_harvest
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
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

private val ActionPadding = 8.dp

/** From this font scale up the buttons stay under what scrolls. */
private const val PIN_FROM_FONT_SCALE = 1.5f
private const val NO_BREAK_SPACE = '\u00A0'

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
    /** Set when it has no harvest date and a suggestion can be asked for. */
    onSuggestClick: (() -> Unit)? = null,
) {
    // At large text the card scrolls, and a button that scrolled with it would be cut in half.
    val isPinned = LocalDensity.current.fontScale >= PIN_FROM_FONT_SCALE
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Spacing.Small,
    ) {
        Column(modifier = Modifier.padding(Spacing.Large)) {
            // What it says scrolls where there isn't room for all of it, and the buttons stay under it.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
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
                reminder?.let { TrayReminderRow(it, today, reminderCallbacks, hasButtons = !isPinned) }
                onSuggestClick?.let { NoHarvestDate(it, hasButton = !isPinned) }
            }
            val pinned = reminder?.takeIf { isPinned }
            if (pinned != null || isHarvestNear || (isPinned && onSuggestClick != null)) {
                // Side by side where there is width for both, as sideways, which saves height.
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.Small),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    pinned?.let { ReminderButtons(it, reminderCallbacks) }
                    if (isPinned) onSuggestClick?.let { SuggestButton(it) }
                    if (isHarvestNear) {
                        Button(onClick = onLogHarvestClick, modifier = Modifier.weight(1f)) {
                            Text(stringResource(Res.string.harvest_log))
                        }
                    }
                }
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = Spacing.Small).offset(x = -ActionPadding),
                horizontalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall),
            ) {
                if (!isHarvestNear && !planting.isPlanned) {
                    CardAction(onClick = onLogHarvestClick) { Text(stringResource(Res.string.harvest_log)) }
                }
                CardAction(onClick = onDetailsClick) { Text(stringResource(Res.string.tray_details)) }
                CardAction(onClick = onClearClick) {
                    val label = if (planting.isPlanned) Res.string.tray_cancel_plan else Res.string.tray_clear
                    Text(stringResource(label))
                }
                CardAction(onClick = onCloseClick) { Text(stringResource(Res.string.dismiss)) }
            }
        }
    }
}

/** Says there is no harvest date, with a button that asks for one unless it is pinned below. */
@Composable
private fun NoHarvestDate(onSuggestClick: () -> Unit, hasButton: Boolean) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.Small),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(Res.string.suggestion_no_harvest_date), style = MaterialTheme.typography.bodyLarge)
        if (hasButton) SuggestButton(onSuggestClick)
    }
}

@Composable
private fun SuggestButton(onClick: () -> Unit) {
    MainOutlinedButton(onClick = onClick) { Text(stringResource(Res.string.suggestion_ask)) }
}

/** A text button with less room at its sides, so four fit on a small phone's card. */
@Composable
private fun CardAction(onClick: () -> Unit, label: @Composable () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = ActionPadding)) { label() }
}

/** When it went in, or once she's picking, since when and the last time she logged. */
@Composable
private fun DateLine(planting: Planting, lastHarvest: LocalDate?, today: LocalDate) {
    val started = planting.harvestStartedDate
    if (started == null) {
        Text(
            text = plantingDateLine(planting, today),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    HarvestLine(
        since = stringResource(Res.string.tray_harvesting_since, shortDate(started, today)),
        last = lastHarvest?.let { stringResource(Res.string.tray_last_harvest, lastHarvestDay(it, today)) },
    )
}

/** The next reminder with a button to finish it, or the question about a plan whose day has passed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrayReminderRow(
    reminder: TrayReminder,
    today: LocalDate,
    callbacks: ReminderCallbacks,
    hasButtons: Boolean,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.Small),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        when (reminder) {
            is TrayReminder.Ask -> {
                Text(
                    text = stringResource(Res.string.reminder_plant_ask, dayDate(reminder.plannedDate, today)),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (hasButtons) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        ReminderButtons(reminder, callbacks)
                    }
                }
            }

            is TrayReminder.Next -> {
                NextReminderText(reminder, today)
                if (hasButtons) ReminderButtons(reminder, callbacks)
            }
        }
    }
}

@Composable
private fun NextReminderText(next: TrayReminder.Next, today: LocalDate) {
    val date = next.row.date ?: return
    Text(
        // The date stays on one line.
        text = stringResource(
            Res.string.reminder_next,
            reminderTitle(next.row.reminder),
            dayDate(date, today).replace(' ', NO_BREAK_SPACE),
        ),
        style = MaterialTheme.typography.bodyLarge,
    )
}

/** What answers the reminder: that she planted or another day, or that it is done. */
@Composable
private fun ReminderButtons(reminder: TrayReminder, callbacks: ReminderCallbacks) {
    when (reminder) {
        is TrayReminder.Ask -> {
            MainOutlinedButton(onClick = { callbacks.onPlantedOnPlan(reminder.reminderId, reminder.plannedDate) }) {
                Text(stringResource(Res.string.reminder_plant_yes))
            }
            TextButton(onClick = { callbacks.onAnotherDay(reminder.reminderId) }) {
                Text(stringResource(Res.string.reminder_plant_another_day))
            }
        }

        is TrayReminder.Next -> {
            val next = reminder.row.reminder
            // Log harvest takes the place of Start harvest here.
            if (reminder.row.date == null || !reminder.canFinish || next.type == ReminderType.Harvest) return
            val label = when (next.type) {
                ReminderType.Plant -> Res.string.reminder_action_planted
                else -> Res.string.done
            }
            MainOutlinedButton(onClick = { callbacks.onFinish(next.id) }) { Text(stringResource(label)) }
        }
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
