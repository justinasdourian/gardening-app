package com.gardeningapp.ui.todo

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import com.gardeningapp.ui.reminders.ReminderBook
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.YearMonth

class TodoSectionsTest {
    /** A Monday. */
    private val today = LocalDate(2026, 7, 6)

    private fun planting(id: Long, planted: LocalDate = today.minusDays(20)) = Planting(
        id = id,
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
    )

    private fun entry(
        id: Long,
        date: LocalDate,
        type: ReminderType = ReminderType.Thin,
        plantingId: Long = id,
        everyDays: Int? = null,
        untilDate: LocalDate? = null,
        title: String? = null,
    ) = TodoEntry(
        reminder = Reminder(
            id = id,
            plantingId = plantingId,
            type = type,
            title = title,
            dueDate = date,
            everyDays = everyDays,
            untilDate = untilDate,
        ),
        planting = planting(plantingId),
        bedName = "Bed 1",
        date = date,
    )

    private fun headings(vararg dates: LocalDate, firstDay: DayOfWeek = DayOfWeek.SUNDAY) = todoSections(
        dates.sorted().mapIndexed { index, date -> entry(index + 1L, date) },
        today,
        firstDay,
    ).map { it.heading }

    @Test
    fun `Today comes first and then Earlier and then what is coming`() {
        val headings = headings(today.minusDays(1), today, today.plusDays(2), today.plusDays(8), today.plusDays(20))

        val expected = listOf(
            TodoHeading.Today,
            TodoHeading.Earlier,
            TodoHeading.ThisWeek,
            TodoHeading.NextWeek,
            TodoHeading.LaterThisMonth(Month.JULY),
        )
        assertEquals(expected, headings)
    }

    @Test
    fun `a week ends on the day before the phone's first day`() {
        val sunday = LocalDate(2026, 7, 12)

        assertEquals(listOf(TodoHeading.NextWeek), headings(sunday, firstDay = DayOfWeek.SUNDAY))
        assertEquals(listOf(TodoHeading.ThisWeek), headings(sunday, firstDay = DayOfWeek.MONDAY))
        assertEquals(LocalDate(2026, 7, 11), weekEnd(today, DayOfWeek.SUNDAY))
        assertEquals(sunday, weekEnd(sunday, DayOfWeek.MONDAY))
    }

    @Test
    fun `later months are named and and another year by its number`() {
        val december = LocalDate(2026, 12, 28)

        val sections = todoSections(
            listOf(entry(1, LocalDate(2027, 1, 20))),
            december,
            DayOfWeek.SUNDAY,
        )

        assertEquals(TodoHeading.Year(2027), sections.single().heading)
        assertEquals(listOf(TodoHeading.LaterMonth(Month.SEPTEMBER)), headings(LocalDate(2026, 9, 1)))
    }

    @Test
    fun `the same action on the same day is one line from 2 plantings up`() {
        val one = todoLines(listOf(entry(1, today)))
        val two = todoLines(listOf(entry(1, today), entry(2, today)))
        val thirty = todoLines((1L..30L).map { entry(it, today) })

        assertEquals(false, one.single().isGroup)
        assertEquals(true, two.single().isGroup)
        assertEquals(30, thirty.single().plantingCount)
    }

    @Test
    fun `different actions and days and custom names stay apart`() {
        val lines = todoLines(
            listOf(
                entry(1, today),
                entry(2, today, type = ReminderType.Fertilize),
                entry(3, today.plusDays(1)),
                entry(4, today, type = ReminderType.Custom, title = "Thin"),
                entry(5, today, type = ReminderType.Custom, title = "Stake"),
            ),
        )

        assertEquals(5, lines.size)
    }

    @Test
    fun `two reminders of one planting are two lines`() {
        val lines = todoLines(
            listOf(
                entry(1, today, type = ReminderType.Custom, plantingId = 1, title = "Stake"),
                entry(2, today, type = ReminderType.Custom, plantingId = 1, title = "Stake"),
            ),
        )

        assertEquals(2, lines.size)
        assertTrue(lines.none { it.isGroup })
        assertEquals(2, lines.map { it.key }.distinct().size)
    }

    @Test
    fun `the calendar shows later rounds of a repeat up to its last day`() {
        val repeat = entry(1, today, everyDays = 14, untilDate = today.plusDays(30))

        val july = calendarEntries(listOf(repeat), YearMonth(2026, 7))
        val august = calendarEntries(listOf(repeat), YearMonth(2026, 8))

        assertEquals(listOf(today, today.plusDays(14)), july.keys.sorted())
        assertEquals(true, july.getValue(today.plusDays(14)).single().isLater)
        assertEquals(listOf(today, today.plusDays(14), today.plusDays(28)), august.keys.sorted())
    }

    @Test
    fun `the bar counts this week and names how many share the next action`() {
        val entries = listOf(
            entry(1, today.minusDays(2)),
            entry(2, today.plusDays(1)),
            entry(3, today.plusDays(1)),
            entry(4, today.plusDays(3), type = ReminderType.Harvest),
            entry(5, today.plusDays(30)),
        )

        val next = requireNotNull(nextReminder(entries, today, weekEnd(today, DayOfWeek.SUNDAY)))

        assertEquals(3, next.thisWeek)
        assertEquals(true, next.isThisWeek)
        assertEquals(2, next.plantingCount)
    }

    @Test
    fun `the bar has nothing to say when everything left is earlier`() {
        assertNull(nextReminder(listOf(entry(1, today.minusDays(2))), today, today))
    }

    @Test
    fun `only reminders of To do are listed and soonest first`() {
        val growing = planting(1, planted = today.minusDays(40))
        val book = ReminderBook(
            mapOf(
                1L to listOf(
                    Reminder(id = 1, plantingId = 1, type = ReminderType.Harvest, dueDate = today.plusDays(9)),
                    // Left To do after 7 days.
                    Reminder(id = 2, plantingId = 1, type = ReminderType.Thin, dueDate = today.minusDays(8)),
                    // Off by default.
                    Reminder(id = 3, plantingId = 1, type = ReminderType.Fertilize, dueDate = today),
                    Reminder(id = 4, plantingId = 1, type = ReminderType.Custom, dueDate = today.minusDays(1)),
                ),
            ),
        )

        val entries = listedEntries(listOf(growing), mapOf(1L to "Bed 1"), book, today)

        assertEquals(listOf(4L, 1L), entries.map { it.reminder.id })
    }
}
