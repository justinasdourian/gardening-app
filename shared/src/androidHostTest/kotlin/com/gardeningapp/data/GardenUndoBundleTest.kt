package com.gardeningapp.data

import com.gardeningapp.data.entity.ReminderEntity
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GardenUndoBundleTest {
    private val reminder = ReminderEntity(
        id = 3,
        plantingId = 7,
        type = ReminderType.Harvest,
        title = null,
        savedReminderId = null,
        dueDate = LocalDate(2028, 2, 29),
        isFixedDate = true,
        everyDays = 7,
        untilDate = LocalDate(2028, 3, 31),
        startingDays = null,
        source = ReminderSource.entries.first(),
        daysBefore = 0,
        firstDoneDate = LocalDate(2028, 1, 31),
        lastDoneDate = null,
        isFinished = false,
        isDismissed = false,
        isReminding = true,
        isKept = false,
    )
    private val before = PlantingState(LocalDate(2027, 12, 31), true, null, null, false, null, null)
    private val after = PlantingState(LocalDate(2028, 1, 1), false, LocalDate(2028, 2, 29), null, false, null, "7b")

    @Test
    fun `a notification's undo reads back the dates it saved`() {
        val undo = GardenUndo(
            reminders = listOf(reminder),
            addedReminderIds = listOf(4),
            plantings = listOf(PlantingChange(7, before, after)),
        )

        val read = undo.toBundle().toGardenUndo()

        assertEquals(listOf(reminder), read.reminders)
        assertEquals(listOf(4L), read.addedReminderIds)
        assertEquals(listOf(PlantingChange(7, before, after)), read.plantings)
    }
}
