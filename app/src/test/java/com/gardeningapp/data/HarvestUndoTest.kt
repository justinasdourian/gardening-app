package com.gardeningapp.data

import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Undo against what was recorded after the action it takes back. */
@RunWith(RobolectricTestRunner::class)
class HarvestUndoTest : DatabaseTestBase() {
    private val today = LocalDate.of(2026, 7, 20)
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
}
