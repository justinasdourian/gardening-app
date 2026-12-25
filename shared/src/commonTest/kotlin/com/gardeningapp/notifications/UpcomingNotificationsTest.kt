package com.gardeningapp.notifications

import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime

class UpcomingNotificationsTest {
    private val today = PlanToday
    private val yesterday = today.minusDays(1)
    private val morning = today.atTime(8, 0)

    private fun upcoming(snapshot: NotificationSnapshot, now: LocalDateTime = morning) =
        NotificationPlan.upcoming(snapshot, yesterday, now)

    private fun dates(planned: List<PlannedNotification>): List<LocalDate> = planned.map { it.at.date }

    private fun several(count: Int) = gardenOf(*Array(count) { reminder(it + 1L, today.plusDays(it / 2)) })

    @Test
    fun `nothing to remind plans nothing`() {
        assertEquals(emptyList(), upcoming(gardenOf()))
    }

    @Test
    fun `one reminder is planned for ten on its day`() {
        val planned = upcoming(gardenOf(reminder(1, today.plusDays(2))))

        assertEquals(listOf(today.plusDays(2).atTime(10, 0)), planned.map { it.at })
    }

    @Test
    fun `sixty are all planned and a sixty-first waits`() {
        assertEquals(60, upcoming(several(60)).size)
        val planned = upcoming(several(61))

        assertEquals(60, planned.size)
        assertEquals((1L..60L).toList(), planned.map { it.item.reminder.id }.sorted())
    }

    @Test
    fun `a repeat fills the list one round at a time`() {
        val planned = upcoming(gardenOf(reminder(1, today, every = 7)))

        assertEquals(List(60) { today.plusDays(it * 7) }, dates(planned))
    }

    @Test
    fun `a repeat stops at its end date`() {
        val planned = upcoming(gardenOf(reminder(1, today, every = 7, until = today.plusDays(15))))

        assertEquals(listOf(today, today.plusDays(7), today.plusDays(14)), dates(planned))
    }

    @Test
    fun `days of notice show it early`() {
        val planned = upcoming(gardenOf(reminder(1, today.plusDays(10), ReminderType.Harvest, daysBefore = 3)))

        assertEquals(listOf(today.plusDays(7)), dates(planned))
        assertEquals(listOf(today.plusDays(10)), planned.map { it.item.due })
    }

    @Test
    fun `something added after ten waits for tomorrow`() {
        val planned = upcoming(gardenOf(reminder(1, today)), now = today.atTime(10, 30))

        assertEquals(listOf(today.plusDays(1).atTime(10, 0)), planned.map { it.at })
    }

    @Test
    fun `ninety days match Android deciding them one alarm at a time`() {
        val garden = gardenOf(
            reminder(1, today),
            reminder(2, today.plusDays(3), ReminderType.Fertilize, every = 14),
            reminder(3, today.plusDays(1), ReminderType.Custom, every = 1, until = today.plusDays(20)),
            reminder(4, today.plusDays(40), ReminderType.Harvest, daysBefore = 7),
            reminder(5, today.plusDays(5), ReminderType.Plant, plantingId = 2),
            reminder(6, today.minusDays(2), ReminderType.Custom, every = 5),
            plantings = listOf(planting(), planting(id = 2, planted = today.plusDays(5), isPlanned = true)),
        )
        val end = today.plusDays(90)

        val android = mutableListOf<PlannedNotification>()
        var last = yesterday
        for (day in generateSequence(today) { it.plusDays(1) }.takeWhile { it <= end }) {
            val alarm = NotificationPlan.nextAlarm(garden, last, null, day.atTime(8, 0))
            if (alarm?.date != day) continue
            android += NotificationPlan.toPost(garden, last, alarm).map { PlannedNotification(alarm, it) }
            last = day
        }
        val ahead = NotificationPlan.upcoming(garden, yesterday, morning, limit = 500).filter { it.at.date <= end }

        assertEquals(android, ahead)
    }
}
