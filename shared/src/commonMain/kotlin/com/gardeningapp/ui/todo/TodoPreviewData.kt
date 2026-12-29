package com.gardeningapp.ui.todo

import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.plusDays
import com.gardeningapp.ui.planting.PlantingPreviewData
import kotlinx.datetime.DayOfWeek

/** A To do list with a group, a harvest and a planting that has no harvest date, for previews. */
object TodoPreviewData {
    val today = PlantingPreviewData.today

    private val planting = PlantingPreviewData.garlic

    private val entries = listOf(
        entry(1, ReminderType.Thin, daysAway = -2),
        entry(2, ReminderType.Fertilize, daysAway = 0),
        entry(3, ReminderType.Fertilize, daysAway = 0, plantingId = planting.id + 1),
        entry(4, ReminderType.Harvest, daysAway = 9),
    )

    val state = TodoUiState(
        isLoaded = true,
        today = today,
        hasPlantings = true,
        sections = todoSections(entries, today, DayOfWeek.SUNDAY),
        undated = listOf(UndatedHarvest(reminderId = 5, plantingId = 3, name = "Shishito Pepper")),
    )

    private fun entry(id: Long, type: ReminderType, daysAway: Long, plantingId: Long = planting.id): TodoEntry {
        val date = today.plusDays(daysAway)
        val reminder = Reminder(id = id, plantingId = plantingId, type = type, dueDate = date)
        return TodoEntry(reminder, planting.copy(id = plantingId), bedName = "Bed 2", date = date)
    }
}
