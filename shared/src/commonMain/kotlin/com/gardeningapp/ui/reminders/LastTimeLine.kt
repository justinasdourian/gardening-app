package com.gardeningapp.ui.reminders

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.LastTime
import com.gardeningapp.data.ReminderType
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_last_time_fertilize
import com.gardeningapp.shared.resources.reminder_last_time_harvest
import com.gardeningapp.shared.resources.reminder_last_time_harvest_length
import com.gardeningapp.shared.resources.reminder_last_time_thin
import com.gardeningapp.ui.harvests.harvestLength
import com.gardeningapp.ui.theme.GardenTheme
import org.jetbrains.compose.resources.pluralStringResource

/** How long it took last time, as a fact. She changes the timing herself if she wants to. */
@Composable
fun LastTimeLine(type: ReminderType, lastTime: LastTime, modifier: Modifier = Modifier) {
    val days = lastTime.days
    val length = lastTime.harvestDays?.let { harvestLength(it) }
    val plural = when (type) {
        ReminderType.Thin -> Res.plurals.reminder_last_time_thin
        ReminderType.Fertilize -> Res.plurals.reminder_last_time_fertilize
        ReminderType.Harvest -> Res.plurals.reminder_last_time_harvest
        ReminderType.Plant, ReminderType.Custom -> return
    }
    Text(
        text = if (type == ReminderType.Harvest && length != null) {
            pluralStringResource(Res.plurals.reminder_last_time_harvest_length, days, days, length)
        } else {
            pluralStringResource(plural, days, days)
        },
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Preview(showBackground = true)
@Composable
private fun LastTimeLinePreview() {
    GardenTheme { LastTimeLine(ReminderType.Harvest, LastTime(days = 55, harvestDays = 29)) }
}
