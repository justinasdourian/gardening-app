package com.gardeningapp.notifications

import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime

class AheadScheduleTest {
    private val today = PlanToday
    private val store = NotificationStore(InMemoryPreferences(), InMemoryPreferences())
    private val schedule = AheadSchedule(store)
    private val garden = gardenOf(
        reminder(1, today),
        reminder(2, today.plusDays(1)),
        reminder(3, today.plusDays(4), every = 7),
    )

    private suspend fun open(now: LocalDateTime): List<PlannedNotification> {
        schedule.settle(garden, now)
        return schedule.plan(garden, now)
    }

    /** Opens the app at [first], lets time pass until [then] and opens it again: nothing shown is planned again. */
    private suspend fun assertNothingShownTwice(first: LocalDateTime, then: LocalDateTime) {
        val shown = open(first).filter { it.at <= then }.map { it.item.reminder.id to it.item.due }

        val again = open(then).map { it.item.reminder.id to it.item.due }

        assertTrue(shown.isNotEmpty())
        assertEquals(emptyList(), again.filter { it in shown })
    }

    @Test
    fun `opening before ten the next day shows nothing twice`() = runTest {
        assertNothingShownTwice(today.atTime(8, 0), today.plusDays(1).atTime(8, 0))
    }

    @Test
    fun `opening after ten the same day shows nothing twice`() = runTest {
        assertNothingShownTwice(today.atTime(8, 0), today.atTime(10, 30))
    }

    @Test
    fun `opening a week later shows nothing twice`() = runTest {
        assertNothingShownTwice(today.atTime(8, 0), today.plusDays(7).atTime(12, 0))
    }

    @Test
    fun `flying west after opening the app shows nothing twice`() = runTest {
        open(today.atTime(8, 0))
        open(today.atTime(10, 30))

        val planned = open(today.atTime(7, 30))

        assertTrue(planned.none { it.item.reminder.id == 1L })
    }

    @Test
    fun `a clock set back a day shows nothing twice`() = runTest {
        open(today.atTime(8, 0))
        open(today.atTime(10, 30))

        val planned = open(today.minusDays(1).atTime(9, 0))

        assertTrue(planned.none { it.item.reminder.id == 1L })
    }

    @Test
    fun `the first planned time is remembered`() = runTest {
        open(today.atTime(8, 0))

        assertEquals(today.atTime(10, 0), store.armedAt())
    }
}
