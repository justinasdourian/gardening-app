package com.gardeningapp.data

import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The fixes from the architect's review of the data and date rules. */
@RunWith(RobolectricTestRunner::class)
class ReminderFixesTest : DatabaseTestBase() {
    private val today = LocalDate.of(2026, 7, 20)
    private lateinit var garden: GardenRepository
    private lateinit var seeds: SeedRepository
    private lateinit var reminders: ReminderRepository
    private var bedId = 0L

    @Before
    fun createRepositories() = runTest {
        garden = GardenRepository(db, preferences)
        seeds = SeedRepository(db, garden.crops)
        reminders = ReminderRepository(db)
        bedId = garden.addBed("Bed 1", 8, 4, BedPlacement(0, 0))
    }

    private suspend fun plant(planted: LocalDate = today.minusDays(40), row: Int = 0, packet: Long? = null) =
        garden.plant(
            bedId,
            BedArea.foot(row, 0),
            "Carrot",
            sowing = Sowing.Sown,
            plantCount = null,
            plantedDate = planted,
            seedPacketId = packet,
            today = today,
        )

    private suspend fun one(plantingId: Long, type: ReminderType) =
        reminders.observeReminders().first().first { it.plantingId == plantingId && it.type == type }

    private suspend fun packet(days: Int?) = seeds.addPacket(
        PacketDraft(
            "Carrot",
            null,
            null,
            SeedAmount.Full,
            null,
            null,
            null,
            GrowingInfo(daysToMaturity = days?.let { DayRange(it) }),
        ),
    )

    private suspend fun planting(id: Long) = checkNotNull(db.plantingDao().getById(id))

    @Test
    fun `Mark not done after the planted date moved brings Thin back on the moved date`() = runTest {
        val planted = today.minusDays(21)
        val id = plant(planted = planted)
        val before = checkNotNull(one(id, ReminderType.Thin).dueDate)
        reminders.markDone(listOf(one(id, ReminderType.Thin).id), today, today)

        garden.updatePlanting(id, "Carrot", null, Sowing.Sown, null, planted.plusDays(7), null, null, today)
        reminders.markNotDone(one(id, ReminderType.Thin).id)

        assertEquals(before.plusDays(7), one(id, ReminderType.Thin).dueDate)
    }

    @Test
    fun `undo after clearing leaves the planting cleared and changes nothing`() = runTest {
        val id = plant()
        val undo = reminders.markDone(listOf(one(id, ReminderType.Harvest).id), today, today)
        garden.clearSquare(id, today, null)

        assertFailsWith<IllegalStateException> { reminders.undo(undo) }

        assertEquals(today, planting(id).removedDate)
        assertEquals(today, planting(id).harvestStartedDate)
    }

    @Test
    fun `undo of marking planted keeps a date corrected since`() = runTest {
        val id = plant(planted = today.plusDays(3))
        val undo = reminders.markDone(listOf(one(id, ReminderType.Plant).id), today, today)
        val corrected = db.plantingDao().getById(id)!!.copy(notes = "Edited")
        db.plantingDao().update(corrected)

        reminders.undo(undo)

        assertEquals("Edited", planting(id).notes)
        assertTrue(planting(id).isPlanned)
        assertEquals(today.plusDays(3), planting(id).plantedDate)
    }

    @Test
    fun `undo of a change whose list entry was deleted brings the reminder back without it`() = runTest {
        val id = plant()
        reminders.add(id, ReminderType.Custom, ReminderDraft(today, title = "Check for hornworms"))
        val added = one(id, ReminderType.Custom)
        val undo = reminders.delete(added.id)
        reminders.settings.deleteSaved(checkNotNull(added.savedReminderId))

        reminders.undo(undo)

        assertNull(one(id, ReminderType.Custom).savedReminderId)
    }

    @Test
    fun `a repeat marked done late counts on to today or later`() = runTest {
        val id = plant()
        reminders.add(id, ReminderType.Fertilize, ReminderDraft(today.minusDays(19), everyDays = 14))

        reminders.markDone(listOf(one(id, ReminderType.Fertilize).id), today.minusDays(19), today)

        assertEquals(today.plusDays(9), one(id, ReminderType.Fertilize).dueDate)
    }

    @Test
    fun `turning Fertilize on puts old rounds ahead of today, and Undo puts them back`() = runTest {
        val id = plant(planted = today.minusDays(31))
        val before = one(id, ReminderType.Fertilize).dueDate

        val switched = reminders.settings.setOn(ReminderType.Fertilize, isOn = true, today = today)
        val rolled = one(id, ReminderType.Fertilize).dueDate
        reminders.undo(switched.undo)

        assertEquals(today.plusDays(11), rolled)
        assertEquals(1, switched.count)
        assertEquals(before, one(id, ReminderType.Fertilize).dueDate)
    }

    @Test
    fun `a new packet changes what Use packet timing offers, not her own date`() = runTest {
        val id = plant(packet = packet(60))
        val own = today.plusDays(5)
        reminders.update(one(id, ReminderType.Harvest).id, ReminderDraft(own))

        seeds.updatePacketDays(id, 90)

        val harvest = one(id, ReminderType.Harvest)
        assertEquals(own, harvest.dueDate)
        assertEquals(90, harvest.startingDays)
        assertEquals(ReminderSource.Packet, harvest.source)
    }

    @Test
    fun `her own date stays hers when the packet is unlinked`() = runTest {
        val id = plant(packet = packet(60))
        val own = today.plusDays(5)
        reminders.update(one(id, ReminderType.Harvest).id, ReminderDraft(own))

        garden.updatePlanting(id, "Carrot", null, Sowing.Sown, null, today.minusDays(40), null, null, today)

        val harvest = one(id, ReminderType.Harvest)
        assertEquals(own, harvest.dueDate)
        assertEquals(45, harvest.startingDays)
        assertEquals(ReminderSource.Her, harvest.source)
    }

    @Test
    fun `saving a dismissed reminder brings it back even when its date is the same`() = runTest {
        val id = plant(planted = today.minusDays(24))
        val thin = one(id, ReminderType.Thin)
        reminders.clearEarlier(today)

        reminders.update(thin.id, ReminderDraft(thin.dueDate))

        assertFalse(one(id, ReminderType.Thin).isDismissed)
    }

    @Test
    fun `last time is skipped when the planted date was moved past the thinning`() = runTest {
        val first = plant(planted = today.minusDays(40))
        reminders.markDone(listOf(one(first, ReminderType.Thin).id), today.minusDays(20), today)
        garden.updatePlanting(first, "Carrot", null, Sowing.Sown, null, today.minusDays(10), null, null, today)
        val second = plant(row = 1)

        assertNull(reminders.lastTime(second, ReminderType.Thin))
    }

    @Test
    fun `a plan can't be cleared, only canceled`() = runTest {
        val id = plant(planted = today.plusDays(2))

        assertFailsWith<IllegalStateException> { garden.clearSquare(id, today.plusDays(2), null) }
    }

    @Test
    fun `a repeat pushed past its last day by a later planted date leaves To do`() = runTest {
        val id = plant(planted = today.minusDays(5))
        val draft = ReminderDraft(today.plusDays(2), everyDays = 7, untilDate = today.plusDays(3))
        reminders.add(id, ReminderType.Fertilize, draft)

        garden.updatePlanting(id, "Carrot", null, Sowing.Sown, null, today, null, null, today)

        val fertilize = one(id, ReminderType.Fertilize)
        val planting = checkNotNull(garden.getPlanting(id))
        assertNotNull(fertilize.dueDate)
        assertFalse(ReminderSchedule.isListed(fertilize, planting, emptyMap(), today))
    }

    private suspend fun SeedRepository.updatePacketDays(plantingId: Long, days: Int) {
        val packetId = checkNotNull(planting(plantingId).seedPacketId)
        val packet = checkNotNull(observePacket(packetId).first())
        updatePacket(
            packetId,
            PacketDraft(
                packet.cropName,
                packet.variety,
                packet.year,
                packet.amount,
                packet.seedCount,
                packet.source,
                packet.notes,
                GrowingInfo(daysToMaturity = DayRange(days)),
            ),
        )
    }
}
