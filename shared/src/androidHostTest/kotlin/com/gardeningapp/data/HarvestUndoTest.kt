package com.gardeningapp.data

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Undo against what was recorded after the action it takes back. */
@RunWith(RobolectricTestRunner::class)
class HarvestUndoTest : DatabaseTestBase() {
    private val today = LocalDate(2026, 7, 20)
    private lateinit var garden: GardenRepository
    private lateinit var harvests: HarvestRepository
    private lateinit var reminders: ReminderRepository
    private var bedId = 0L

    @Before
    fun createRepositories() = runTest {
        garden = GardenRepository(db, preferences)
        harvests = garden.harvests
        reminders = ReminderRepository(db)
        bedId = garden.addBed("Bed 1", 8, 4, BedPlacement(0, 0))
    }

    private suspend fun planting(id: Long) = requireNotNull(garden.getPlanting(id))

    /** A plan marked planted today, and the Undo of that. */
    private suspend fun markedPlanted(): Pair<Long, GardenUndo> {
        val id = garden.plantFoot(bedId, 0, 0, "Tomato", plantedDate = today.plusDays(5), today = today)
        val plant = reminders.observeReminders().first()
            .first { it.plantingId == id && it.type == ReminderType.Plant }
        return id to reminders.markDone(listOf(plant.id), today, today)
    }

    @Test
    fun `undoing Mark planted is refused once a harvest is logged`() = runTest {
        val (id, undo) = markedPlanted()
        harvests.log(id, today, null, today)
        val before = planting(id)

        assertFailsWith<IllegalStateException> { reminders.undos.undo(undo) }

        assertEquals(before, planting(id))
    }

    @Test
    fun `undoing Mark planted is refused once she taps Start harvest`() = runTest {
        val (id, undo) = markedPlanted()
        reminders.setHarvestStarted(id, today, today)
        val before = planting(id)

        assertFailsWith<IllegalStateException> { reminders.undos.undo(undo) }

        assertEquals(before, planting(id))
    }

    /** Removes the garden everything so far is in, history and all. */
    private suspend fun deleteTheGarden() {
        val first = garden.gardens.all.first().single().id
        garden.gardens.add("Plot")
        garden.gardens.remove(first, today, deletesHistory = true)
    }

    @Test
    fun `undo is refused once the planting is deleted`() = runTest {
        val (_, marked) = markedPlanted()
        val id = garden.plantFoot(bedId, 0, 1, "Kale", plantedDate = today.minusDays(60), today = today)
        harvests.log(id, today, null, today)
        val deleted = harvests.delete(harvests.observeForPlanting(id).first().single().id)
        val reminder = reminders.observeReminders().first().first { it.plantingId == id }
        val done = reminders.markDone(listOf(reminder.id), today, today)
        deleteTheGarden()

        for (undo in listOf(marked, deleted, done)) {
            assertFailsWith<IllegalStateException> { reminders.undos.undo(undo) }
        }
    }

    @Test
    fun `undoing an edit leaves a harvest deleted since deleted`() = runTest {
        val id = garden.plantFoot(bedId, 0, 0, "Tomato", plantedDate = today.minusDays(60), today = today)
        harvests.log(id, today, null, today)
        val harvest = harvests.observeForPlanting(id).first().single()
        val undo = harvests.edit(harvest.id, today.minusDays(1), "A few", today)
        harvests.delete(harvest.id)

        garden.undos.undo(undo)

        assertTrue(harvests.observeForPlanting(id).first().isEmpty())
    }

    @Test
    fun `undoing a corrected Start harvest day is refused once the planted date passes the old one`() = runTest {
        val id = garden.plantFoot(bedId, 0, 0, "Tomato", plantedDate = today.minusDays(60), today = today)
        reminders.setHarvestStarted(id, today.minusDays(10), today)
        val undo = reminders.setHarvestStarted(id, today.minusDays(3), today)
        garden.updatePlanting(id, "Tomato", null, Sowing.Planted, 1, today.minusDays(5), null, null, today)
        val before = planting(id)

        assertFailsWith<IllegalStateException> { reminders.undos.undo(undo) }

        assertEquals(before, planting(id))
    }

    @Test
    fun `undoing Undo clear is refused once Start harvest is moved past the old clear date`() = runTest {
        val id = garden.plantFoot(bedId, 0, 0, "Tomato", plantedDate = today.minusDays(60), today = today)
        garden.clearSquare(id, today.minusDays(5), null)
        val undo = garden.undoClear(id)
        reminders.setHarvestStarted(id, today.minusDays(2), today)

        assertFailsWith<IllegalStateException> { garden.undos.undo(undo) }

        assertNull(planting(id).removedDate)
    }
}
