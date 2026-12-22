package com.gardeningapp.ui.reminders

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.data.ReminderType
import com.gardeningapp.ui.theme.GardenTheme

/** How long it took last time, as a fact. She changes the timing herself if she wants to. */
@Composable
fun LastTimeLine(type: ReminderType, days: Int, modifier: Modifier = Modifier) {
    val plural = when (type) {
        ReminderType.Thin -> R.plurals.reminder_last_time_thin
        ReminderType.Fertilize -> R.plurals.reminder_last_time_fertilize
        ReminderType.Harvest -> R.plurals.reminder_last_time_harvest
        ReminderType.Plant, ReminderType.Custom -> return
    }
    Text(
        text = pluralStringResource(plural, days, days),
        modifier = modifier,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Preview(showBackground = true)
@Composable
private fun LastTimeLinePreview() {
    GardenTheme { LastTimeLine(ReminderType.Thin, days = 26) }
}
