package com.gardeningapp.ui.reminders

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderSource
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import com.gardeningapp.data.plusMonths
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.date_tomorrow
import com.gardeningapp.shared.resources.reminder_chip_next_saturday
import com.gardeningapp.shared.resources.reminder_chip_next_week
import com.gardeningapp.shared.resources.reminder_chip_saturday
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate

class EditReminderFormTest {
    /** A Monday. */
    private val today = LocalDate(2026, 7, 6)
    private val planted = today.minusDays(20)

    private fun planting(isPlanned: Boolean = false, date: LocalDate = planted) = Planting(
        id = 1,
        bedId = 1,
        area = BedArea.foot(0, 0),
        cropId = 1,
        cropName = "Carrot",
        variety = null,
        sowing = Sowing.Sown,
        plantCount = null,
        plantedDate = date,
        removedDate = null,
        notes = null,
        isCanceled = false,
        seedPacketId = null,
        isPlanned = isPlanned,
    )

    private fun thin(due: LocalDate) = Reminder(
        id = 1,
        plantingId = 1,
        type = ReminderType.Thin,
        dueDate = due,
        startingDays = 21,
        source = ReminderSource.Usual,
    )

    @Test
    fun `a late reminder offers quick dates and has nothing to save until one is picked`() {
        val form = EditReminderForm.editing(thin(today.minusDays(1)), planting(), today, lastTime = null)

        assertFalse(form.canSave)
        assertFalse(form.isCounted)
        assertEquals(
            listOf(Res.string.date_tomorrow, Res.string.reminder_chip_saturday, Res.string.reminder_chip_next_week),
            form.choices.map { it.labelRes },
        )
        assertTrue(form.withDue(today.plusDays(1)).canSave)
    }

    @Test
    fun `on a Friday the coming Saturday is tomorrow and so it offers the one after`() {
        val friday = LocalDate(2026, 7, 10)

        val choices = dayChoices(friday)

        assertEquals(LocalDate(2026, 7, 18), choices[1].date)
        assertEquals(Res.string.reminder_chip_next_saturday, choices[1].labelRes)
    }

    @Test
    fun `days typed before today start at today`() {
        val form = EditReminderForm.editing(thin(today.plusDays(1)), planting(), today, lastTime = null)

        assertEquals(today, form.withDays(3).due)
        assertEquals(planted.plusDays(30), form.withDays(30).due)
    }

    @Test
    fun `a crop planted today can have a reminder today but not before`() {
        val sownToday = planting(date = today)

        val form = EditReminderForm.adding(ReminderType.Custom, sownToday, today, days = 0, everyDays = null)

        assertEquals(today, form.earliestDate)
        assertEquals(today, form.withDays(0).due)
    }

    @Test
    fun `a planned crop edits timing without a calendar`() {
        val plan = planting(isPlanned = true, date = today.plusDays(7))

        val form = EditReminderForm.editing(thin(today.plusDays(28)), plan, today, lastTime = null)

        assertTrue(form.isRelative)
        assertFalse(form.hasCalendar)
        assertEquals(1, form.withDays(0).days)
    }

    @Test
    fun `a new reminder already past starts from today instead`() {
        val form = EditReminderForm.adding(ReminderType.Custom, planting(), today, days = 0, everyDays = null)

        assertEquals(today.plusDays(7), form.due)
        assertTrue(form.isNaming)
        assertFalse(form.canSave)
        assertTrue(form.copy(title = "Water").canSave)
    }

    @Test
    fun `an until date never falls before the reminder itself`() {
        val form = EditReminderForm.editing(thin(today.plusDays(1)), planting(), today, lastTime = null)
            .withRepeating(true)
            .withUntilDate(true)

        val moved = form.withDue(today.plusMonths(6))

        assertEquals(today.plusMonths(6).plusDays(1), moved.untilDate)
    }
}
