package com.gardeningapp.data

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HarvestRepositoryTest : DatabaseTestBase() {
    private val today = LocalDate(2026, 7, 20)
    private val planted = today.minusDays(60)
    private lateinit var garden: GardenRepository
    private lateinit var harvests: HarvestRepository
    private lateinit var reminders: ReminderRepository
    private var bedId = 0L
    private var id = 0L

    @Before
    fun plantTomato() = runTest {
        garden = GardenRepository(db, preferences)
        harvests = HarvestRepository(db)
        reminders = ReminderRepository(db)
        bedId = garden.addBed("Bed 1", 8, 4, BedPlacement(0, 0))
        id = garden.plantFoot(bedId, 0, 0, "Tomato", plantedDate = planted, notes = "Staked", today = today)
    }

    private suspend fun planting(plantingId: Long = id) = requireNotNull(garden.getPlanting(plantingId))

    private suspend fun rows() = db.harvestDao().getForPlanting(id)

    private suspend fun log(date: LocalDate, details: String? = null) = harvests.log(id, date, details, today)

    @Test
    fun `the first logged harvest starts the harvest, and two can share a day`() = runTest {
        log(today.minusDays(2), "A bowl  ")
        log(today.minusDays(2))
        log(today)

        assertEquals(today.minusDays(2), planting().harvestStartedDate)
        assertNull(planting().ownHarvestStartDate)
        assertEquals(listOf("A bowl", null, null), rows().map { it.details })
    }

    @Test
    fun `the start is the earlier of her Start harvest day and the log`() = runTest {
        reminders.setHarvestStarted(id, today.minusDays(5), today)

        log(today.minusDays(2))
        val afterLater = planting().harvestStartedDate
        log(today.minusDays(9))

        assertEquals(today.minusDays(5), afterLater)
        assertEquals(today.minusDays(9), planting().harvestStartedDate)
        assertEquals(today.minusDays(5), planting().ownHarvestStartDate)
    }

    @Test
    fun `a harvest runs from the planted date to today`() = runTest {
        log(planted)
        log(today)

        assertFailsWith<IllegalArgumentException> { log(planted.minusDays(1)) }
        assertFailsWith<IllegalArgumentException> { log(today.plusDays(1)) }
        assertEquals(2, rows().size)
    }

    @Test
    fun `planned and cleared plantings take no new harvest`() = runTest {
        val plan = garden.plantFoot(bedId, 1, 0, "Kale", plantedDate = today.plusDays(5), today = today)
        garden.clearSquare(id, today, null)

        assertFailsWith<IllegalStateException> { harvests.log(plan, today, null, today) }
        assertFailsWith<IllegalStateException> { log(today) }
    }

    @Test
    fun `log and clear takes the crop out that day and keeps its notes, and Undo takes both back`() = runTest {
        val undo = harvests.logAndClear(id, today.minusDays(1), "The last ones", today)
        val cleared = planting()

        garden.undos.undo(undo)

        assertEquals(today.minusDays(1), cleared.removedDate)
        assertEquals("Staked", cleared.notes)
        assertNull(planting().removedDate)
        assertNull(planting().harvestStartedDate)
        assertEquals(emptyList(), rows())
    }

    @Test
    fun `log and clear is refused before a later harvest, and logs nothing`() = runTest {
        log(today)

        assertFailsWith<IllegalArgumentException> { harvests.logAndClear(id, today.minusDays(1), null, today) }
        assertNull(planting().removedDate)
        assertEquals(1, rows().size)
    }

    @Test
    fun `a planting can't come out before its last harvest`() = runTest {
        log(today.minusDays(3))

        assertFailsWith<IllegalArgumentException> { garden.clearSquare(id, today.minusDays(4), null) }
        garden.clearSquare(id, today.minusDays(3), null)

        assertEquals(today.minusDays(3), planting().removedDate)
    }

    @Test
    fun `with nothing logged, a planting can't come out before the day she tapped Start harvest`() = runTest {
        reminders.setHarvestStarted(id, today.minusDays(3), today)

        assertFailsWith<IllegalArgumentException> { garden.clearSquare(id, today.minusDays(4), null) }
        garden.clearSquare(id, today.minusDays(3), null)

        assertEquals(today.minusDays(3), planting().removedDate)
    }

    @Test
    fun `once a harvest is logged before her Start harvest day, only the harvest limits the clear date`() = runTest {
        reminders.setHarvestStarted(id, today, today)
        log(today.minusDays(3))

        assertFailsWith<IllegalArgumentException> { garden.clearSquare(id, today.minusDays(4), null) }
        garden.clearSquare(id, today.minusDays(3), null)

        assertEquals(today.minusDays(3), planting().removedDate)
    }

    @Test
    fun `log and clear works before her Start harvest day, and undoing its Undo clear clears it again`() = runTest {
        reminders.setHarvestStarted(id, today, today)

        harvests.logAndClear(id, today.minusDays(3), null, today)
        val cleared = planting().removedDate
        garden.undos.undo(garden.undoClear(id))

        assertEquals(today.minusDays(3), cleared)
        assertEquals(today.minusDays(3), planting().removedDate)
    }

    @Test
    fun `the planted date can move up to the first harvest, not past it`() = runTest {
        log(today.minusDays(3))

        suspend fun move(to: LocalDate) =
            garden.updatePlanting(id, "Tomato", null, Sowing.Planted, 1, to, null, null, today)

        assertFailsWith<IllegalArgumentException> { move(today.minusDays(2)) }
        move(today.minusDays(3))

        assertEquals(today.minusDays(3), planting().plantedDate)
    }

    @Test
    fun `a cleared planting's harvest can be edited up to the day it came out`() = runTest {
        log(today.minusDays(8))
        garden.clearSquare(id, today.minusDays(4), null)
        val harvest = rows().single()

        assertFailsWith<IllegalArgumentException> { harvests.edit(harvest.id, today.minusDays(3), null, today) }
        assertFailsWith<IllegalArgumentException> { harvests.edit(harvest.id, planted.minusDays(1), null, today) }
        val undo = harvests.edit(harvest.id, today.minusDays(4), "Green ones", today)
        val edited = rows().single()
        garden.undos.undo(undo)

        assertEquals(today.minusDays(4) to "Green ones", edited.date to edited.details)
        assertEquals(harvest, rows().single())
    }

    @Test
    fun `deleting the only harvest returns it to growing, and Undo puts the row back under its id`() = runTest {
        log(today.minusDays(2), "A few")
        val harvest = rows().single()

        val undo = harvests.delete(harvest.id)
        val without = planting().harvestStartedDate
        garden.undos.undo(undo)

        assertNull(without)
        assertEquals(harvest, rows().single())
    }

    @Test
    fun `deleting the only harvest keeps a harvest she started herself`() = runTest {
        reminders.setHarvestStarted(id, today.minusDays(5), today)
        log(today.minusDays(7))

        harvests.delete(rows().single().id)

        assertEquals(today.minusDays(5), planting().harvestStartedDate)
    }

    @Test
    fun `a logged harvest takes Harvest out of To do, and deleting it brings it back`() = runTest {
        suspend fun isHarvestListed(): Boolean {
            val reminder = reminders.observeReminders().first().first { it.type == ReminderType.Harvest }
            val usual = reminders.settings.observeUsual().first()
            return ReminderSchedule.isListed(reminder, planting(), usual, today)
        }
        val harvestReminder = reminders.observeReminders().first().first { it.type == ReminderType.Harvest }
        reminders.update(harvestReminder.id, ReminderDraft(today))
        val before = isHarvestListed()

        log(today)
        val logged = isHarvestListed()
        harvests.delete(rows().single().id)

        assertEquals(listOf(true, false, true), listOf(before, logged, isHarvestListed()))
    }
}
