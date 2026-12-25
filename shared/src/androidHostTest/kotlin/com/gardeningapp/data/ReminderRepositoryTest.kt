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

@RunWith(RobolectricTestRunner::class)
class ReminderRepositoryTest : DatabaseTestBase() {
    private val today = LocalDate(2026, 7, 6)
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

    private suspend fun plant(
        row: Int = 0,
        planted: LocalDate = today.minusDays(20),
        sowing: Sowing = Sowing.Sown,
        crop: String = "Carrot",
        packet: Long? = null,
    ) = garden.plant(
        bedId,
        BedArea.foot(row, 0),
        crop,
        sowing = sowing,
        plantCount = if (sowing == Sowing.Planted) 1 else null,
        plantedDate = planted,
        seedPacketId = packet,
        today = today,
    )

    private suspend fun packet(days: Int?) = seeds.addPacket(
        PacketDraft(
            "Carrot",
            null,
            null,
            SeedAmount.Full,
            null,
            null,
            null,
            GrowingInfo(daysToMaturity = days?.let { DayRange(it, it + 10) }),
        ),
    )

    private suspend fun of(plantingId: Long) =
        reminders.observeReminders().first().filter { it.plantingId == plantingId }.associateBy { it.type }

    private suspend fun one(plantingId: Long, type: ReminderType) = of(plantingId).getValue(type)

    @Test
    fun `planting makes its reminders from the packet and the usual timing`() = runTest {
        val id = plant(packet = packet(60))

        val made = of(id)

        val planted = today.minusDays(20)
        assertEquals(planted.plusDays(60), made.getValue(ReminderType.Harvest).dueDate)
        assertEquals(ReminderSource.Packet, made.getValue(ReminderType.Harvest).source)
        assertEquals(planted.plusDays(21), made.getValue(ReminderType.Thin).dueDate)
        assertEquals(14, made.getValue(ReminderType.Fertilize).everyDays)
        assertNull(made[ReminderType.Plant])
    }

    @Test
    fun `a future date makes a plan that stays one after the day passes`() = runTest {
        val id = plant(planted = today.plusDays(2))

        garden.updatePlanting(
            id,
            "Carrot",
            null,
            Sowing.Sown,
            null,
            today.plusDays(2),
            notes = "Later",
            seedPacketId = null,
            today = today.plusDays(9),
        )

        assertTrue(checkNotNull(garden.getPlanting(id)).isPlanned)
        assertTrue(ReminderType.Plant in of(id))
    }

    @Test
    fun `changing the date to today puts a plan in the ground and moves its reminders`() = runTest {
        val id = plant(planted = today.plusDays(7))

        garden.updatePlanting(id, "Carrot", null, Sowing.Sown, null, today, null, null, today)

        assertEquals(false, garden.getPlanting(id)?.isPlanned)
        assertEquals(today.plusDays(21), one(id, ReminderType.Thin).dueDate)
    }

    @Test
    fun `marking a plan planted late records the day and recounts from it`() = runTest {
        val id = plant(planted = today.plusDays(1))
        val later = today.plusDays(5)

        reminders.markDone(listOf(one(id, ReminderType.Plant).id), later, later)

        val planting = checkNotNull(garden.getPlanting(id))
        assertEquals(later, planting.plantedDate)
        assertEquals(false, planting.isPlanned)
        assertEquals(later.plusDays(21), one(id, ReminderType.Thin).dueDate)
    }

    @Test
    fun `undo takes a planted plan back to planned with its dates`() = runTest {
        val id = plant(planted = today.plusDays(3))
        val thin = one(id, ReminderType.Thin)

        val undo = reminders.markDone(listOf(one(id, ReminderType.Plant).id), today, today)
        reminders.undos.undo(undo)

        assertTrue(checkNotNull(garden.getPlanting(id)).isPlanned)
        assertEquals(today.plusDays(3), garden.getPlanting(id)?.plantedDate)
        assertEquals(thin.dueDate, one(id, ReminderType.Thin).dueDate)
    }

    @Test
    fun `starting a harvest records the day, which can be changed or taken back`() = runTest {
        val id = plant()
        val harvest = one(id, ReminderType.Harvest)

        reminders.markDone(listOf(harvest.id), today, today)
        reminders.setHarvestStarted(id, today.minusDays(1), today)
        assertEquals(today.minusDays(1), garden.getPlanting(id)?.harvestStartedDate)
        reminders.setHarvestStarted(id, null, today)

        assertNull(garden.getPlanting(id)?.harvestStartedDate)
    }

    @Test
    fun `nothing can be marked done in the future or before it was planted`() = runTest {
        val id = plant()
        val thin = one(id, ReminderType.Thin).id

        assertFailsWith<IllegalArgumentException> { reminders.markDone(listOf(thin), today.plusDays(1), today) }
        assertFailsWith<IllegalArgumentException> { reminders.markDone(listOf(thin), today.minusDays(30), today) }
        assertNull(one(id, ReminderType.Thin).lastDoneDate)
    }

    @Test
    fun `deleting Harvest keeps its date and stops reminding`() = runTest {
        val id = plant(packet = packet(60))
        val harvest = one(id, ReminderType.Harvest)

        reminders.delete(harvest.id)

        assertEquals(harvest.dueDate, one(id, ReminderType.Harvest).dueDate)
        assertEquals(false, one(id, ReminderType.Harvest).isReminding)
    }

    @Test
    fun `deleting Thin removes it, and Undo brings it back`() = runTest {
        val id = plant()
        val thin = one(id, ReminderType.Thin)

        val undo = reminders.delete(thin.id)
        assertNull(of(id)[ReminderType.Thin])
        reminders.undos.undo(undo)

        assertEquals(thin, one(id, ReminderType.Thin))
    }

    @Test
    fun `an edit does not bring back a deleted reminder`() = runTest {
        val id = plant()
        reminders.delete(one(id, ReminderType.Thin).id)

        garden.updatePlanting(id, "Carrot", null, Sowing.Sown, null, today.minusDays(19), null, null, today)

        assertNull(of(id)[ReminderType.Thin])
    }

    @Test
    fun `switching from sown to planted drops Thin and back again adds it`() = runTest {
        val id = plant()
        val planted = today.minusDays(20)

        garden.updatePlanting(id, "Carrot", null, Sowing.Planted, 3, planted, null, null, today)
        assertNull(of(id)[ReminderType.Thin])
        garden.updatePlanting(id, "Carrot", null, Sowing.Sown, null, planted, null, null, today)

        assertEquals(planted.plusDays(21), one(id, ReminderType.Thin).dueDate)
    }

    @Test
    fun `linking a packet or changing its days moves Harvest`() = runTest {
        val id = plant()
        val days = packet(null)

        garden.updatePlanting(id, "Carrot", null, Sowing.Sown, null, today.minusDays(20), null, days, today)
        assertNull(one(id, ReminderType.Harvest).dueDate)
        seeds.updatePacket(
            days,
            PacketDraft(
                "Carrot",
                null,
                null,
                SeedAmount.Full,
                null,
                null,
                null,
                GrowingInfo(daysToMaturity = DayRange(70)),
            ),
        )

        assertEquals(today.plusDays(50), one(id, ReminderType.Harvest).dueDate)
    }

    @Test
    fun `a harvest date she set survives a packet change`() = runTest {
        val days = packet(60)
        val id = plant(packet = days)
        val own = today.plusDays(3)
        reminders.update(one(id, ReminderType.Harvest).id, ReminderDraft(own))

        garden.updatePlanting(id, "Carrot", null, Sowing.Sown, null, today.minusDays(20), null, null, today)

        assertEquals(own, one(id, ReminderType.Harvest).dueDate)
    }

    @Test
    fun `moving Plant moves the plan and everything counted from it`() = runTest {
        val id = plant(planted = today.plusDays(3))

        reminders.update(one(id, ReminderType.Plant).id, ReminderDraft(today.plusDays(10)))

        assertEquals(today.plusDays(10), garden.getPlanting(id)?.plantedDate)
        assertEquals(today.plusDays(31), one(id, ReminderType.Thin).dueDate)
    }

    @Test
    fun `adding a custom reminder saves it to her list, and renaming there reaches the planting`() = runTest {
        val id = plant()

        reminders.add(id, ReminderType.Custom, ReminderDraft(today.plusDays(4), everyDays = 7, title = "Hornworms"))
        val saved = reminders.settings.observeSaved().first().single()
        reminders.settings.updateSaved(saved.id, "Look for hornworms", saved.days, saved.everyDays)

        assertEquals("Look for hornworms", one(id, ReminderType.Custom).title)
        assertEquals(24, saved.days)
    }

    @Test
    fun `deleting a saved reminder keeps it on the planting and can be undone`() = runTest {
        val id = plant()
        reminders.add(id, ReminderType.Custom, ReminderDraft(today, title = "Stake"))
        val saved = reminders.settings.observeSaved().first().single()

        val undo = reminders.settings.deleteSaved(saved.id)
        assertNull(one(id, ReminderType.Custom).savedReminderId)
        reminders.undos.undo(undo)

        assertEquals(saved.id, one(id, ReminderType.Custom).savedReminderId)
    }

    @Test
    fun `a custom title must be present and at most sixty code points`() = runTest {
        val id = plant()

        assertFailsWith<IllegalArgumentException> {
            reminders.add(id, ReminderType.Custom, ReminderDraft(today, title = "   "))
        }
        assertFailsWith<IllegalArgumentException> {
            reminders.add(id, ReminderType.Custom, ReminderDraft(today, title = "a".repeat(61)))
        }
    }

    @Test
    fun `switching a type off hides it, and Undo restores what she added herself`() = runTest {
        val id = plant(planted = today.minusDays(2))
        reminders.add(id, ReminderType.Fertilize, ReminderDraft(today.plusDays(5)))

        val off = reminders.settings.setOn(ReminderType.Fertilize, false, today)
        assertEquals(false, one(id, ReminderType.Fertilize).isKept)
        reminders.undos.undo(off)

        assertTrue(one(id, ReminderType.Fertilize).isKept)
    }

    @Test
    fun `usual timing applies to new plantings and reset restores the defaults`() = runTest {
        reminders.settings.setTiming(ReminderType.Thin, days = 10)
        val id = plant()
        reminders.settings.reset()
        val next = plant(row = 1)

        assertEquals(today.minusDays(10), one(id, ReminderType.Thin).dueDate)
        assertEquals(today.plusDays(1), one(next, ReminderType.Thin).dueDate)
    }

    @Test
    fun `clearing Earlier moves repeats on and dismisses the rest without marking anything done`() = runTest {
        val id = plant(planted = today.minusDays(24))
        reminders.settings.setOn(ReminderType.Fertilize, true, today)
        reminders.add(id, ReminderType.Fertilize, ReminderDraft(today.minusDays(2), everyDays = 14))

        val undo = reminders.clearEarlier(today)

        assertEquals(today.plusDays(12), one(id, ReminderType.Fertilize).dueDate)
        assertTrue(one(id, ReminderType.Thin).isDismissed)
        assertNull(one(id, ReminderType.Thin).lastDoneDate)
        reminders.undos.undo(undo)
        assertEquals(false, one(id, ReminderType.Thin).isDismissed)
    }

    @Test
    fun `moving the planted date past a done day keeps the done day`() = runTest {
        val id = plant()
        val doneOn = today.minusDays(10)
        reminders.markDone(listOf(one(id, ReminderType.Thin).id), doneOn, today)

        garden.updatePlanting(id, "Carrot", null, Sowing.Sown, null, today.minusDays(5), null, null, today)

        assertEquals(doneOn, one(id, ReminderType.Thin).lastDoneDate)
        assertTrue(one(id, ReminderType.Thin).isFinished)
    }

    @Test
    fun `skipping a repeat moves it one round on`() = runTest {
        val id = plant()
        val fertilize = one(id, ReminderType.Fertilize)

        reminders.skip(fertilize.id, today)

        assertEquals(checkNotNull(fertilize.dueDate).plusDays(14), one(id, ReminderType.Fertilize).dueDate)
    }

    @Test
    fun `canceling a plan can be undone while its ground is open`() = runTest {
        val id = plant(planted = today.plusDays(3))

        val undo = garden.cancelPlan(id)
        assertTrue(of(id).isEmpty())
        reminders.undos.undo(undo)

        assertNull(garden.getPlanting(id)?.removedDate)
        assertEquals(false, garden.getPlanting(id)?.isCanceled)
        assertTrue(ReminderType.Plant in of(id))
    }

    @Test
    fun `undoing a canceled plan fails when something else took its ground`() = runTest {
        val id = plant(planted = today.plusDays(3))
        val undo = garden.cancelPlan(id)
        plant()

        assertFailsWith<AreaOverlapException> { reminders.undos.undo(undo) }
        assertTrue(checkNotNull(garden.getPlanting(id)).isCanceled)
    }

    @Test
    fun `last time counts days from the newest other planting of the same kind`() = runTest {
        val older = plant(planted = today.minusDays(60))
        reminders.markDone(listOf(one(older, ReminderType.Thin).id), today.minusDays(34), today)
        garden.clearSquare(older, today.minusDays(5), null)
        val planted = plant(row = 1, sowing = Sowing.Planted)
        val id = plant()

        assertEquals(LastTime(26), reminders.lastTime(id, ReminderType.Thin))
        assertNull(reminders.lastTime(id, ReminderType.Harvest))
        assertNull(reminders.lastTime(planted, ReminderType.Thin))
    }

    @Test
    fun `last time's harvest says how long she picked, and nothing for a length of zero or less`() = runTest {
        suspend fun lastLength(startedDaysBeforeClear: Long, newerBy: Int): Int? {
            val cleared = today.minusDays(5)
            // Each older planting is newer than the one before, so it is the one that counts.
            val older = plant(planted = today.minusDays(100L - newerBy))
            garden.clearSquare(older, cleared, null)
            // Written straight to the row, since clearing before the start is refused now but saved data may have it.
            val row = requireNotNull(db.plantingDao().getById(older))
            db.plantingDao().update(row.copy(harvestStartedDate = cleared.minusDays(startedDaysBeforeClear)))
            val id = plant()
            val length = reminders.lastTime(id, ReminderType.Harvest)?.harvestDays
            garden.clearSquare(id, today, null)
            return length
        }

        assertEquals(
            listOf(13, 14, null, null),
            listOf(13L, 14L, 0L, -1L).mapIndexed { index, days ->
                lastLength(days, index)
            },
        )
    }

    @Test
    fun `turning notifications off for a planting keeps its reminders`() = runTest {
        val id = plant()

        reminders.setNotifying(id, false)

        assertEquals(false, garden.getPlanting(id)?.isNotifying)
        assertTrue(of(id).isNotEmpty())
    }

    @Test
    fun `last time prefers the same packet, then its year, over a newer planting`() = runTest {
        suspend fun tomatoPacket(year: Int) =
            seeds.addPacket(PacketDraft("Carrot", null, year, SeedAmount.Full, null, null, null))
        suspend fun thinned(row: Int, packet: Long?, planted: Long, days: Long) {
            val older = plant(row = row, planted = today.minusDays(planted), packet = packet)
            reminders.markDone(listOf(one(older, ReminderType.Thin).id), today.minusDays(planted - days), today)
        }
        val mine = tomatoPacket(2025)
        thinned(row = 1, packet = tomatoPacket(2025), planted = 90, days = 30)
        thinned(row = 2, packet = null, planted = 40, days = 12)
        val id = plant(packet = mine)

        val sameYear = reminders.lastTime(id, ReminderType.Thin)
        thinned(row = 3, packet = mine, planted = 70, days = 21)
        val samePacket = reminders.lastTime(id, ReminderType.Thin)

        assertEquals(listOf(LastTime(30), LastTime(21)), listOf(sameYear, samePacket))
    }
}
