package com.gardeningapp.data

import com.gardeningapp.data.entity.ReminderEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate

class GardenUndoJsonTest {
    private val day = LocalDate(2026, 7, 6)

    private val full = ReminderEntity(
        id = 4,
        plantingId = 2,
        type = ReminderType.Custom,
        title = "Water \"well\"",
        savedReminderId = 9,
        dueDate = day,
        isFixedDate = true,
        everyDays = 3,
        untilDate = day,
        startingDays = 5,
        source = ReminderSource.entries.last(),
        daysBefore = 1,
        firstDoneDate = day,
        lastDoneDate = day,
        isFinished = true,
        isDismissed = true,
        isReminding = false,
        isKept = true,
    )

    private val bare = full.copy(
        id = 5,
        type = ReminderType.Thin,
        title = null,
        savedReminderId = null,
        dueDate = null,
        everyDays = null,
        untilDate = null,
        startingDays = null,
        firstDoneDate = null,
        lastDoneDate = null,
    )

    @Test
    fun `an undo goes to text and back unchanged`() {
        val before = PlantingState(day, true, null, null, false, null, null)
        val after = PlantingState(day, false, day, day, true, "Bed 2", "7b")
        val undo = GardenUndo(
            reminders = listOf(full, bare),
            addedReminderIds = listOf(7, 8),
            plantings = listOf(PlantingChange(2, before, after)),
        )

        val read = gardenUndoFromJson(undo.toJson())

        assertEquals(undo.reminders, read.reminders)
        assertEquals(undo.addedReminderIds, read.addedReminderIds)
        assertEquals(undo.plantings, read.plantings)
    }
}
