package com.gardeningapp.data

import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.Test

class ReminderScheduleTest {
    private val today = LocalDate.of(2026, 7, 6)
    private val usual = usualByType(emptyList())

    private fun planting(
        planted: LocalDate = today.minusDays(30),
        isPlanned: Boolean = false,
        harvestStarted: LocalDate? = null,
    ) = Planting(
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
        harvestStartedDate = harvestStarted,
    )

    private fun reminder(type: ReminderType, due: LocalDate? = today, every: Int? = null, until: LocalDate? = null) =
        Reminder(plantingId = 1, type = type, dueDate = due, everyDays = every, untilDate = until)

    private fun isListed(reminder: Reminder, planting: Planting = planting(), on: LocalDate = today) =
        ReminderSchedule.isListed(reminder, planting, usual + onFertilize, on)

    private val onFertilize =
        ReminderType.Fertilize to UsualReminder.default(ReminderType.Fertilize).copy(isOn = true)

    @Test
    fun `an unmarked repeat gives way to its next round, however many were missed`() {
        val fertilize = reminder(ReminderType.Fertilize, due = today.minusDays(45), every = 14)

        val due = ReminderSchedule.dueOn(fertilize, planting(), today)

        assertEquals(today.minusDays(3), due)
    }

    @Test
    fun `a round that falls today is today's, and one still ahead waits`() {
        val onTheDay = reminder(ReminderType.Fertilize, due = today.minusDays(14), every = 14)
        val ahead = reminder(ReminderType.Fertilize, due = today.plusDays(3), every = 14)

        assertEquals(today, ReminderSchedule.dueOn(onTheDay, planting(), today))
        assertEquals(today.plusDays(3), ReminderSchedule.dueOn(ahead, planting(), today))
    }

    @Test
    fun `a repeat stops rolling at its last day`() {
        val fertilize =
            reminder(ReminderType.Fertilize, due = today.minusDays(40), every = 14, until = today.minusDays(20))

        assertEquals(today.minusDays(26), ReminderSchedule.dueOn(fertilize, planting(), today))
    }

    @Test
    fun `plant is due on the planted date`() {
        val plan = planting(planted = today.plusDays(4), isPlanned = true)

        assertEquals(today.plusDays(4), ReminderSchedule.dueOn(reminder(ReminderType.Plant, due = null), plan, today))
    }

    @Test
    fun `thin leaves To do after seven days`() {
        assertTrue(isListed(reminder(ReminderType.Thin, due = today.minusDays(7))))
        assertFalse(isListed(reminder(ReminderType.Thin, due = today.minusDays(8))))
    }

    @Test
    fun `a long repeat leaves after seven days and comes back at its next round`() {
        val fertilize = reminder(ReminderType.Fertilize, due = today.minusDays(10), every = 30)

        assertFalse(isListed(fertilize))
        assertTrue(isListed(fertilize, on = today.plusDays(20)))
    }

    @Test
    fun `plant and harvest wait for an answer`() {
        val plan = planting(planted = today.minusDays(60), isPlanned = true)

        assertTrue(isListed(reminder(ReminderType.Plant, due = null), plan))
        assertTrue(isListed(reminder(ReminderType.Harvest, due = today.minusDays(60))))
    }

    @Test
    fun `a planned crop shows only Plant, and a planted one everything but`() {
        val plan = planting(planted = today.plusDays(3), isPlanned = true)

        assertFalse(isListed(reminder(ReminderType.Thin), plan))
        assertFalse(isListed(reminder(ReminderType.Plant, due = null)))
    }

    @Test
    fun `harvest drops out once harvesting starts and the rest carry on`() {
        val picking = planting(harvestStarted = today)

        assertFalse(isListed(reminder(ReminderType.Harvest), picking))
        assertTrue(isListed(reminder(ReminderType.Fertilize, every = 14), picking))
    }

    @Test
    fun `finished, dismissed and silenced reminders stay out`() {
        assertFalse(isListed(reminder(ReminderType.Thin).copy(isFinished = true)))
        assertFalse(isListed(reminder(ReminderType.Thin).copy(isDismissed = true)))
        assertFalse(isListed(reminder(ReminderType.Harvest).copy(isReminding = false)))
        assertFalse(isListed(reminder(ReminderType.Harvest, due = null)))
    }

    @Test
    fun `a type switched off hides its reminders unless she added one herself`() {
        val off = mapOf(ReminderType.Thin to UsualReminder.default(ReminderType.Thin).copy(isOn = false))
        val thin = reminder(ReminderType.Thin)

        assertFalse(ReminderSchedule.isListed(thin, planting(), off, today))
        assertTrue(ReminderSchedule.isListed(thin.copy(isKept = true), planting(), off, today))
    }

    @Test
    fun `plant and custom reminders can't be switched off`() {
        val off = ReminderType.entries.filter { it != ReminderType.Custom }
            .associateWith { UsualReminder.default(it).copy(isOn = false) }

        assertTrue(ReminderSchedule.isOn(reminder(ReminderType.Plant), off))
        assertTrue(ReminderSchedule.isOn(reminder(ReminderType.Custom), off))
    }

    @Test
    fun `growing plantings without a harvest date ask for one`() {
        val harvest = reminder(ReminderType.Harvest, due = null)
        val plan = planting(isPlanned = true)

        assertTrue(ReminderSchedule.needsHarvestDate(harvest, planting(), usual))
        assertFalse(ReminderSchedule.needsHarvestDate(harvest, plan, usual))
        assertFalse(ReminderSchedule.needsHarvestDate(harvest.copy(isReminding = false), planting(), usual))
    }

    @Test
    fun `marking thin done finishes it and remembers the first day`() {
        val done = ReminderSchedule.markedDone(reminder(ReminderType.Thin), today, today)

        assertTrue(done.isFinished)
        assertEquals(today, done.firstDoneDate)
    }

    @Test
    fun `a repeat counts its next round from the day she did it, across a leap day`() {
        val day = LocalDate.of(2028, 2, 20)

        val done = ReminderSchedule.markedDone(reminder(ReminderType.Fertilize, every = 14), day, day)

        assertEquals(LocalDate.of(2028, 3, 5), done.dueDate)
        assertFalse(done.isFinished)
    }

    @Test
    fun `a repeat ends when the next round would pass its last day`() {
        val fertilize = reminder(ReminderType.Fertilize, every = 14, until = today.plusDays(13))

        assertTrue(ReminderSchedule.markedDone(fertilize, today, today).isFinished)
    }

    @Test
    fun `correcting the day recounts from it, and not done reopens`() {
        val done = ReminderSchedule.markedDone(reminder(ReminderType.Fertilize, every = 14), today, today)

        val corrected = ReminderSchedule.doneDayChanged(done, today.minusDays(2), today)
        val reopened = ReminderSchedule.markedNotDone(corrected)

        assertEquals(today.plusDays(12), corrected.dueDate)
        assertEquals(today.minusDays(2), corrected.firstDoneDate)
        assertNull(reopened.lastDoneDate)
    }

    @Test
    fun `moving the planted date leaves fixed dates and anything done once`() {
        val thin = reminder(ReminderType.Thin)

        assertEquals(today.plusDays(5), ReminderSchedule.shifted(thin, 5).dueDate)
        assertEquals(today, ReminderSchedule.shifted(thin.copy(isFixedDate = true), 5).dueDate)
        assertEquals(today, ReminderSchedule.shifted(thin.copy(firstDoneDate = today), 5).dueDate)
    }

    @Test
    fun `the packet moves harvest unless she set her own date`() {
        val planted = LocalDate.of(2026, 1, 31)
        val fromPacket = ReminderSchedule.create(1, planted, UsualReminder.default(ReminderType.Harvest), 60)

        val moved = ReminderSchedule.withPacketDays(fromPacket, planted, 30)
        val own = ReminderSchedule.withPacketDays(fromPacket.copy(dueDate = planted.plusDays(70)), planted, 30)

        assertEquals(LocalDate.of(2026, 3, 2), moved.dueDate)
        assertEquals(planted.plusDays(70), own.dueDate)
    }

    @Test
    fun `a harvest with no packet days gets no date until the packet has them`() {
        val blank = ReminderSchedule.create(1, today, UsualReminder.default(ReminderType.Harvest), null)

        val dated = ReminderSchedule.withPacketDays(blank, today, 50)

        assertNull(blank.dueDate)
        assertEquals(today.plusDays(50), dated.dueDate)
        assertEquals(ReminderSource.Packet, dated.source)
    }

    @Test
    fun `only sown plantings get Thin, and only planned ones Plant`() {
        assertEquals(
            listOf(ReminderType.Plant, ReminderType.Harvest, ReminderType.Fertilize),
            ReminderSchedule.typesFor(isPlanned = true, Sowing.Planted),
        )
        assertEquals(
            listOf(ReminderType.Harvest, ReminderType.Thin, ReminderType.Fertilize),
            ReminderSchedule.typesFor(isPlanned = false, Sowing.Sown),
        )
    }
}
