package com.gardeningapp.notifications

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.UsualReminder
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import org.junit.Test

class NotificationPlanTest {
    private val today = LocalDate(2026, 7, 6)
    private val morning = today.atTime(8, 0)
    private val ten = today.atTime(10, 0)
    private val noon = today.atTime(12, 0)
    private val yesterday = today.minusDays(1)

    private fun planting(
        planted: LocalDate = today.minusDays(30),
        isPlanned: Boolean = false,
        isNotifying: Boolean = true,
        harvest: LocalDate? = null,
        removed: LocalDate? = null,
    ) = Planting(
        id = 1,
        bedId = 1,
        area = BedArea.foot(0, 0),
        cropId = 1,
        cropName = "Carrot",
        variety = "Nantes",
        sowing = Sowing.Sown,
        plantCount = null,
        plantedDate = planted,
        removedDate = removed,
        notes = null,
        isCanceled = false,
        seedPacketId = null,
        isPlanned = isPlanned,
        harvestStartedDate = harvest,
        isNotifying = isNotifying,
    )

    private fun thin(due: LocalDate, id: Long = 1) =
        Reminder(id = id, plantingId = 1, type = ReminderType.Thin, dueDate = due)

    private fun snapshot(
        vararg reminders: Reminder,
        planting: Planting = planting(),
        isOn: Boolean = true,
        usual: Map<ReminderType, UsualReminder> = emptyMap(),
    ) = NotificationSnapshot(isOn, reminders.toList(), mapOf(1L to planting), mapOf(1L to "Bed 2"), usual)

    private fun posted(snapshot: NotificationSnapshot, last: LocalDate?, now: LocalDateTime = ten) =
        NotificationPlan.toPost(snapshot, last, now).map { it.due }

    private fun next(
        snapshot: NotificationSnapshot,
        last: LocalDate? = yesterday,
        now: LocalDateTime = morning,
        armed: LocalDateTime? = null,
    ) = NotificationPlan.nextAlarm(snapshot, last, armed, now)

    @Test
    fun `a reminder due today posts once`() {
        val snapshot = snapshot(thin(today))

        assertEquals(listOf(today), posted(snapshot, yesterday))
        assertEquals(emptyList(), posted(snapshot, today))
    }

    @Test
    fun `before the first run only today counts, so past dates never notify`() {
        val snapshot = snapshot(thin(yesterday, id = 1), thin(today, id = 2))

        assertEquals(listOf(today), posted(snapshot, last = null))
    }

    @Test
    fun `today does not post before ten`() {
        assertEquals(emptyList(), posted(snapshot(thin(today)), yesterday.minusDays(1), morning))
    }

    @Test
    fun `a phone off for two days catches up both`() {
        val snapshot = snapshot(thin(yesterday.minusDays(1), 1), thin(yesterday, 2), thin(today, 3))

        val days = posted(snapshot, today.minusDays(3))

        assertEquals(listOf(today, yesterday, today.minusDays(2)), days)
    }

    @Test
    fun `a phone off for ten days catches up only the last three`() {
        val snapshot = snapshot(*(0L..8L).map { thin(today.minusDays(it), id = it + 1) }.toTypedArray())

        val days = posted(snapshot, today.minusDays(10))

        assertEquals(listOf(0L, 1L, 2L, 3L).map { today.minusDays(it) }, days)
    }

    @Test
    fun `a repeat posts only its newest round`() {
        val repeat = thin(today.minusDays(4)).copy(type = ReminderType.Fertilize, everyDays = 2)
        val usual = mapOf(ReminderType.Fertilize to UsualReminder(ReminderType.Fertilize, true, 28, 14))

        assertEquals(listOf(today), posted(snapshot(repeat, usual = usual), today.minusDays(5)))
    }

    @Test
    fun `a repeat rings again at its next round`() {
        val repeat = Reminder(id = 1, plantingId = 1, type = ReminderType.Custom, dueDate = today, everyDays = 7)

        assertEquals(today.plusDays(7).atTime(10, 0), next(snapshot(repeat), last = today, now = noon))
        assertNull(next(snapshot(repeat.copy(untilDate = today)), last = today, now = noon))
    }

    @Test
    fun `days of notice bring the notification forward`() {
        val harvest = Reminder(
            id = 1,
            plantingId = 1,
            type = ReminderType.Harvest,
            dueDate = today.plusDays(3),
            daysBefore = 3,
        )

        assertEquals(listOf(today.plusDays(3)), posted(snapshot(harvest), yesterday))
    }

    @Test
    fun `each reason to stay quiet posts nothing and sets no alarm`() {
        val due = thin(today)
        val plant = Reminder(id = 2, plantingId = 1, type = ReminderType.Plant)
        val harvest = thin(today).copy(type = ReminderType.Harvest)
        val off = UsualReminder(ReminderType.Thin, false, 21)
        val plantOff = UsualReminder(ReminderType.Plant, false, 0)
        val quiet = listOf(
            snapshot(due, isOn = false),
            snapshot(due, planting = planting(isNotifying = false)),
            snapshot(due, planting = planting(isPlanned = true, planted = today)),
            snapshot(due, planting = planting(removed = today)),
            snapshot(due, usual = mapOf(ReminderType.Thin to off)),
            snapshot(due.copy(isFinished = true)),
            snapshot(due.copy(isDismissed = true)),
            snapshot(harvest.copy(isReminding = false)),
            snapshot(harvest, planting = planting(harvest = yesterday)),
            snapshot(
                plant,
                planting = planting(isPlanned = true, planted = today),
                usual = mapOf(ReminderType.Plant to plantOff),
            ),
        )

        quiet.forEach {
            assertEquals(emptyList(), posted(it, yesterday))
            assertNull(next(it))
        }
    }

    @Test
    fun `a planned planting notifies only its Plant reminder`() {
        val plant = Reminder(id = 2, plantingId = 1, type = ReminderType.Plant)
        val planned = planting(isPlanned = true, planted = today)

        val posted = NotificationPlan.toPost(snapshot(plant, thin(today), planting = planned), yesterday, ten)

        assertEquals(listOf(ReminderType.Plant), posted.map { it.reminder.type })
    }

    @Test
    fun `at most 40 post in a run`() {
        val many = (1L..50L).map { thin(today, id = it) }.toTypedArray()

        assertEquals(40, posted(snapshot(*many), yesterday).size)
    }

    @Test
    fun `the alarm is ten on the next day with something to say`() {
        assertEquals(ten, next(snapshot(thin(today))))
        assertEquals(today.plusDays(4).atTime(10, 0), next(snapshot(thin(today.plusDays(4)))))
    }

    @Test
    fun `after ten, something added today waits for tomorrow`() {
        val alarm = next(snapshot(thin(today)), now = noon)

        assertEquals(today.plusDays(1).atTime(10, 0), alarm)
    }

    @Test
    fun `an alarm that never rang rings at once, such as after a restart`() {
        val alarm = next(snapshot(thin(today)), now = noon, armed = ten)

        assertEquals(noon, alarm)
    }

    @Test
    fun `an alarm that did ring is not repeated`() {
        assertNull(next(snapshot(thin(today)), last = today, now = noon, armed = ten))
    }

    @Test
    fun `a last run from a clock set far ahead is ignored`() {
        assertEquals(ten, next(snapshot(thin(today)), last = today.plusDays(100)))
    }

    @Test
    fun `flying west never posts a day again`() {
        assertEquals(emptyList(), posted(snapshot(thin(today)), today.plusDays(1)))
    }

    @Test
    fun `a posted notification stays true until the reminder moves or is answered`() {
        val reminder = thin(yesterday)

        assertTrue(NotificationPlan.isCurrent(snapshot(reminder), 1, yesterday, today))
        assertTrue(NotificationPlan.isCurrent(snapshot(reminder, isOn = false), 1, yesterday, today))
        assertFalse(NotificationPlan.isCurrent(snapshot(thin(today.plusDays(2))), 1, yesterday, today))
        assertFalse(NotificationPlan.isCurrent(snapshot(reminder.copy(isFinished = true)), 1, yesterday, today))
        assertFalse(NotificationPlan.isCurrent(snapshot(), 1, yesterday, today))
    }
}
