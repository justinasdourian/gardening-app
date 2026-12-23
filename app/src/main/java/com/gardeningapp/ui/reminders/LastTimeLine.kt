package com.gardeningapp.ui.reminders

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.LastTime
import com.gardeningapp.data.ReminderType
import com.gardeningapp.ui.harvests.harvestLength
import com.gardeningapp.ui.theme.GardenTheme

/** How long it took last time, as a fact. She changes the timing herself if she wants to. */
@Composable
fun LastTimeLine(type: ReminderType, lastTime: LastTime, modifier: Modifier = Modifier) {
    val days = lastTime.days
    val length = lastTime.harvestDays?.let { harvestLength(it) }
    val plural = when (type) {
        ReminderType.Thin -> R.plurals.reminder_last_time_thin
        ReminderType.Fertilize -> R.plurals.reminder_last_time_fertilize
        ReminderType.Harvest -> R.plurals.reminder_last_time_harvest
        ReminderType.Plant, ReminderType.Custom -> return
    }
    Text(
        text = if (type == ReminderType.Harvest && length != null) {
            pluralStringResource(R.plurals.reminder_last_time_harvest_length, days, days, length)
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
