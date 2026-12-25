package com.gardeningapp.ui.reminders

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate

class ReminderRowsTest {
    private val today = LocalDate(2026, 7, 6)

    private fun planting(planted: LocalDate = today.minusDays(20), isPlanned: Boolean = false) = Planting(
        id = 1,
        bedId = 1,
        area = BedArea.foot(0, 0),
        cropId = 1,
        cropName = "Carrot",
        variety = null,
        sowing = Sowing.Sown,
        plantCount = null,
        plantedDate = planted,
        removedDate = null,
        notes = null,
        isCanceled = false,
        seedPacketId = null,
        isPlanned = isPlanned,
    )

    private fun book(vararg reminders: Reminder) = ReminderBook(mapOf(1L to reminders.toList()))

    private fun reminder(id: Long, type: ReminderType, due: LocalDate? = null) =
        Reminder(id = id, plantingId = 1, type = type, dueDate = due)

    @Test
    fun `rows run soonest first and then ones without a date and and leave out types that are off`() {
        val book = book(
            reminder(1, ReminderType.Harvest),
            reminder(2, ReminderType.Thin, today.plusDays(1)),
            reminder(3, ReminderType.Fertilize, today.plusDays(2)),
        )

        val rows = plantingRows(planting(), book, today)

        assertEquals(listOf(ReminderType.Thin, ReminderType.Harvest), rows.map { it.reminder.type })
    }

    @Test
    fun `the tray offers to finish a reminder within seven days`() {
        val near = book(reminder(1, ReminderType.Thin, today.plusDays(7)))
        val far = book(reminder(1, ReminderType.Thin, today.plusDays(8)))

        assertEquals(true, assertIs<TrayReminder.Next>(trayReminder(planting(), near, today)).canFinish)
        assertEquals(false, assertIs<TrayReminder.Next>(trayReminder(planting(), far, today)).canFinish)
    }

    @Test
    fun `a plan whose day has passed asks whether it went in`() {
        val plan = planting(planted = today.minusDays(1), isPlanned = true)
        val book = book(reminder(1, ReminderType.Plant), reminder(2, ReminderType.Thin, today.plusDays(20)))

        val asked = assertIs<TrayReminder.Ask>(trayReminder(plan, book, today))

        assertEquals(today.minusDays(1), asked.plannedDate)
    }

    @Test
    fun `a plan due today is next and not a question`() {
        val plan = planting(planted = today, isPlanned = true)

        assertIs<TrayReminder.Next>(trayReminder(plan, book(reminder(1, ReminderType.Plant)), today))
    }

    @Test
    fun `canceling a plan doesn't count a Harvest reminder that was deleted`() {
        val plan = planting(planted = today.plusDays(3), isPlanned = true)
        val harvest = reminder(2, ReminderType.Harvest)
        val kept = book(reminder(1, ReminderType.Plant), harvest)
        val deleted = book(reminder(1, ReminderType.Plant), harvest.copy(isReminding = false))

        assertEquals(2, remindersLostByCanceling(plan, kept, today))
        assertEquals(1, remindersLostByCanceling(plan, deleted, today))
    }

    @Test
    fun `with nothing in To do the tray says nothing`() {
        assertNull(trayReminder(planting(), book(reminder(1, ReminderType.Harvest)), today))
    }
}
