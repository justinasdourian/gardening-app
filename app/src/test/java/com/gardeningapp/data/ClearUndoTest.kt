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
class ClearUndoTest : DatabaseTestBase() {
    private val today = LocalDate(2026, 7, 20)
    private val planted = today.minusDays(30)
    private lateinit var garden: GardenRepository
    private lateinit var reminders: ReminderRepository
    private var bedId = 0L
    private var id = 0L

    @Before
    fun plantGarlic() = runTest {
        garden = GardenRepository(db, preferences)
        reminders = ReminderRepository(db)
        bedId = garden.addBed("Bed 1", 8, 4, BedPlacement(0, 0))
        id = garden.plantFoot(bedId, 0, 0, "Garlic", plantedDate = planted, today = today)
    }

    private suspend fun planting() = requireNotNull(garden.getPlanting(id))

    private suspend fun reminderRows() = db.reminderDao().getForPlanting(id)

    @Test
    fun `undoing a clear puts the planting back and keeps the notes typed while clearing`() = runTest {
        val rows = reminderRows()
        val undo = garden.clearSquare(id, today, "Small heads")

        garden.undos.undo(undo)

        assertNull(planting().removedDate)
        assertEquals("Small heads", planting().notes)
        assertNull(db.plantingDao().getById(id)?.clearedBedName)
        assertEquals(rows, reminderRows())
    }

    @Test
    fun `Undo clear works later, and its own Undo clears it again`() = runTest {
        garden.clearSquare(id, today, null)

        val undo = garden.undoClear(id)
        val back = planting().removedDate
        garden.undos.undo(undo)

        assertNull(back)
        assertEquals(today, planting().removedDate)
        assertEquals("Bed 1", db.plantingDao().getById(id)?.clearedBedName)
    }

    @Test
    fun `it can't come back onto ground that a growing or planned crop took`() = runTest {
        val undo = garden.clearSquare(id, today, null)
        garden.plantFoot(bedId, 0, 0, "Kale", plantedDate = today.plusDays(9), today = today)

        assertFailsWith<AreaOverlapException> { garden.undos.undo(undo) }
        assertFailsWith<AreaOverlapException> { garden.undoClear(id) }
        assertEquals(today, planting().removedDate)
    }

    @Test
    fun `it can't come back once the bed was removed`() = runTest {
        val undo = garden.clearSquare(id, today, null)
        garden.removeBed(bedId, today)

        assertFailsWith<IllegalStateException> { garden.undos.undo(undo) }
        assertFailsWith<IllegalStateException> { garden.undoClear(id) }
        assertEquals(today, planting().removedDate)
    }

    @Test
    fun `an older Undo can't revive a cleared planting`() = runTest {
        val older = reminders.setHarvestStarted(id, today, today)
        garden.clearSquare(id, today, null)

        assertFailsWith<IllegalStateException> { reminders.undos.undo(older) }
        assertEquals(today, planting().removedDate)
    }

    @Test
    fun `a restored planting follows its packet's days as they are now`() = runTest {
        val seeds = SeedRepository(db, garden.crops)
        fun draft(days: Int) = PacketDraft(
            "Garlic",
            null,
            null,
            SeedAmount.Full,
            null,
            null,
            null,
            GrowingInfo(daysToMaturity = DayRange(days, days)),
        )
        val packet = seeds.addPacket(draft(60))
        val fromPacket = garden.plantFoot(
            bedId,
            1,
            0,
            "Garlic",
            plantedDate = planted,
            seedPacketId = packet,
            today = today,
        )
        garden.clearSquare(fromPacket, today, null)
        seeds.updatePacket(packet, draft(90))

        garden.undoClear(fromPacket)

        val harvest = reminders.observeReminders().first()
            .first { it.plantingId == fromPacket && it.type == ReminderType.Harvest }
        assertEquals(planted.plusDays(90), harvest.dueDate)
    }
}
