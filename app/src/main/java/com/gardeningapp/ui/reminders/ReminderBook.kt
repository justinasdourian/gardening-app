package com.gardeningapp.ui.reminders

import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SavedReminder
import com.gardeningapp.data.UsualReminder

/** The reminders of every planting in a bed, with her usual timing and her own list. */
data class ReminderBook(
    val byPlanting: Map<Long, List<Reminder>> = emptyMap(),
    val usual: Map<ReminderType, UsualReminder> = emptyMap(),
    val saved: List<SavedReminder> = emptyList(),
) {
    fun of(plantingId: Long): List<Reminder> = byPlanting[plantingId].orEmpty()

    fun byId(reminderId: Long): Reminder? = byPlanting.values.flatten().firstOrNull { it.id == reminderId }
}
