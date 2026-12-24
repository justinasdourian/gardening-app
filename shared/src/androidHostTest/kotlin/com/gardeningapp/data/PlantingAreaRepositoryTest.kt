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

/** The area, sowing and overlap rules. A 4 column by 8 row bed is 384 by 768 units. */
@RunWith(RobolectricTestRunner::class)
class PlantingAreaRepositoryTest : DatabaseTestBase() {
    private val today = LocalDate(2026, 4, 15)
    private val later = LocalDate(2026, 9, 1)

    private lateinit var repo: GardenRepository
    private var bedId = 0L

    @Before
    fun createRepository() = runTest {
        repo = GardenRepository(db, preferences)
        bedId = repo.addBed("Bed 1", rowCount = 8, columnCount = 4, BedPlacement(0, 0))
    }

    private suspend fun plant(
        area: BedArea,
        crop: String = "Kale",
        sowing: Sowing = Sowing.Planted,
        plantCount: Int? = if (sowing == Sowing.Planted) 1 else null,
        on: LocalDate = today,
    ) = repo.plant(
        bedId,
        area,
        crop,
        sowing = sowing,
        plantCount = plantCount,
        plantedDate = on,
        seedPacketId = null,
        today = today,
    )

    @Test
    fun `a planting keeps its area, sowing and count`() = runTest {
        val id = plant(BedArea(10, 20, 100, 200), sowing = Sowing.Planted, plantCount = 6)

        val planting = checkNotNull(repo.getPlanting(id))

        assertEquals(BedArea(10, 20, 100, 200), planting.area)
        assertEquals(Sowing.Planted, planting.sowing)
        assertEquals(6, planting.plantCount)
    }

    @Test
    fun `plantings that only share an edge are fine`() = runTest {
        plant(BedArea(0, 0, 96, 96))

        plant(BedArea(96, 0, 96, 96), crop = "Basil")
        plant(BedArea(0, 96, 96, 96), crop = "Chard")

        assertEquals(3, repo.observeActivePlantings(bedId).first().size)
    }

    @Test
    fun `overlapping a growing planting names it`() = runTest {
        val growing = plant(BedArea(0, 0, 96, 96))

        val failure = assertFailsWith<AreaOverlapException> { plant(BedArea(50, 50, 96, 96), crop = "Basil") }

        assertEquals(listOf(growing), failure.plantingIds)
    }

    @Test
    fun `a planned planting claims its ground too`() = runTest {
        val planned = plant(BedArea(0, 0, 96, 96), on = later)

        val failure = assertFailsWith<AreaOverlapException> { plant(BedArea(0, 0, 96, 96), crop = "Basil") }

        assertEquals(listOf(planned), failure.plantingIds)
    }

    @Test
    fun `a cleared planting frees its ground and keeps its last area`() = runTest {
        val first = plant(BedArea(0, 0, 96, 96))
        repo.clearSquare(first, removedDate = later, notes = null)

        plant(BedArea(0, 0, 192, 96), crop = "Basil")

        assertEquals(BedArea(0, 0, 96, 96), checkNotNull(repo.getPlanting(first)).area)
    }

    @Test
    fun `an area outside the bed or under 2 inches is rejected and nothing is planted`() = runTest {
        assertFailsWith<IllegalArgumentException> { plant(BedArea(300, 0, 96, 96)) }
        assertFailsWith<IllegalArgumentException> { plant(BedArea(-1, 0, 96, 96)) }
        assertFailsWith<IllegalArgumentException> { plant(BedArea(0, 700, 96, 96)) }
        assertFailsWith<IllegalArgumentException> { plant(BedArea(0, 0, 15, 96)) }
        assertFailsWith<IllegalArgumentException> { plant(BedArea(0, 0, 96, 15)) }

        assertEquals(emptyList(), repo.observeActivePlantings(bedId).first())
    }

    @Test
    fun `a sown planting has no count and a planted one needs one`() = runTest {
        assertFailsWith<IllegalArgumentException> { plant(BedArea(0, 0, 96, 96), sowing = Sowing.Sown, plantCount = 3) }
        assertFailsWith<IllegalArgumentException> {
            plant(BedArea(0, 0, 96, 96), sowing = Sowing.Planted, plantCount = null)
        }
        assertFailsWith<IllegalArgumentException> {
            plant(BedArea(0, 0, 96, 96), sowing = Sowing.Planted, plantCount = 0)
        }

        val sown = plant(BedArea(0, 0, 96, 96), sowing = Sowing.Sown)

        assertNull(checkNotNull(repo.getPlanting(sown)).plantCount)
    }

    @Test
    fun `planting remembers the sowing for the crop`() = runTest {
        assertNull(repo.crops.rememberedSowing("Carrot"))
        plant(BedArea(0, 0, 96, 96), crop = "Carrot", sowing = Sowing.Sown)
        plant(BedArea(96, 0, 96, 96), crop = "Tomato", sowing = Sowing.Planted)

        assertEquals(Sowing.Sown, repo.crops.rememberedSowing(" carrot "))
        assertEquals(Sowing.Planted, repo.crops.rememberedSowing("Tomato"))
        assertNull(repo.crops.rememberedSowing("Squash"))
    }

    @Test
    fun `switching to sown drops the count and remembers it, and switching back needs a count`() = runTest {
        val id = plant(BedArea(0, 0, 96, 96), plantCount = 4)

        update(id, Sowing.Sown, plantCount = 4)

        val sown = checkNotNull(repo.getPlanting(id))
        assertEquals(Sowing.Sown, sown.sowing)
        assertNull(sown.plantCount)
        assertEquals(Sowing.Sown, repo.crops.rememberedSowing("Kale"))
        assertFailsWith<IllegalArgumentException> { update(id, Sowing.Planted, plantCount = null) }

        update(id, Sowing.Planted, plantCount = 2)

        assertEquals(2, checkNotNull(repo.getPlanting(id)).plantCount)
        assertEquals(Sowing.Planted, repo.crops.rememberedSowing("Kale"))
    }

    @Test
    fun `editing a planting never changes its area`() = runTest {
        val id = plant(BedArea(10, 20, 100, 200))

        update(id, Sowing.Sown, plantCount = null)

        assertEquals(BedArea(10, 20, 100, 200), checkNotNull(repo.getPlanting(id)).area)
    }

    @Test
    fun `changing the area moves a planting and keeps everything else`() = runTest {
        val packet = SeedRepository(db, repo.crops).addPacket(
            PacketDraft("Kale", "Lacinato", 2025, SeedAmount.Full, null, null, null),
        )
        val id = repo.plant(
            bedId = bedId,
            area = BedArea(0, 0, 96, 96),
            cropName = "Kale",
            variety = "Lacinato",
            sowing = Sowing.Planted,
            plantCount = 3,
            plantedDate = today,
            notes = "Slow start",
            seedPacketId = packet,
            today = today,
        )

        repo.changeArea(id, bedId, BedArea(96, 48, 120, 40))

        val planting = checkNotNull(repo.getPlanting(id))
        assertEquals(BedArea(96, 48, 120, 40), planting.area)
        assertEquals("Lacinato", planting.variety)
        assertEquals(3, planting.plantCount)
        assertEquals(today, planting.plantedDate)
        assertEquals("Slow start", planting.notes)
        assertEquals(packet, planting.seedPacketId)
    }

    @Test
    fun `a planting can overlap its own old area but not a neighbor`() = runTest {
        val id = plant(BedArea(0, 0, 96, 96))
        val neighbor = plant(BedArea(96, 0, 96, 96), crop = "Basil")

        repo.changeArea(id, bedId, BedArea(10, 10, 80, 80))
        val failure = assertFailsWith<AreaOverlapException> { repo.changeArea(id, bedId, BedArea(0, 0, 150, 96)) }

        assertEquals(listOf(neighbor), failure.plantingIds)
        assertEquals(BedArea(10, 10, 80, 80), checkNotNull(repo.getPlanting(id)).area)
    }

    @Test
    fun `changing the area to somewhere outside the bed is rejected`() = runTest {
        val id = plant(BedArea(0, 0, 96, 96))

        assertFailsWith<IllegalArgumentException> { repo.changeArea(id, bedId, BedArea(300, 0, 96, 96)) }
        assertFailsWith<IllegalArgumentException> { repo.changeArea(id, bedId, BedArea(0, 0, 8, 96)) }
    }

    @Test
    fun `a cleared or canceled planting can't change its area`() = runTest {
        val cleared = plant(BedArea(0, 0, 96, 96))
        repo.clearSquare(cleared, removedDate = today, notes = null)
        val canceled = plant(BedArea(96, 0, 96, 96), crop = "Basil", on = later)
        repo.cancelPlan(canceled)

        assertFailsWith<IllegalStateException> { repo.changeArea(cleared, bedId, BedArea(0, 96, 96, 96)) }
        assertFailsWith<IllegalStateException> { repo.changeArea(canceled, bedId, BedArea(0, 96, 96, 96)) }
    }

    @Test
    fun `a planting moves into another bed, planned ones too, and keeps its record`() = runTest {
        val other = repo.addBed("Bed 2", rowCount = 3, columnCount = 3, BedPlacement(6, 0))
        val id = plant(BedArea(0, 0, 96, 96), on = later)

        repo.changeArea(id, other, BedArea(96, 96, 96, 96))

        val planting = checkNotNull(repo.getPlanting(id))
        assertEquals(other, planting.bedId)
        assertEquals(BedArea(96, 96, 96, 96), planting.area)
        assertEquals(later, planting.plantedDate)
        assertEquals(emptyList(), repo.observeActivePlantings(bedId).first())
    }

    @Test
    fun `notes and packet survive a move to another bed`() = runTest {
        val other = repo.addBed("Bed 2", rowCount = 3, columnCount = 3, BedPlacement(6, 0))
        val draft = PacketDraft("Kale", null, 2026, SeedAmount.Full, seedCount = null, source = null, notes = null)
        val packet = SeedRepository(db, repo.crops).addPacket(draft)
        val id = repo.plant(
            bedId,
            BedArea(0, 0, 96, 96),
            "Kale",
            sowing = Sowing.Sown,
            plantCount = null,
            plantedDate = today,
            notes = "Under netting",
            seedPacketId = packet,
            today = today,
        )

        repo.changeArea(id, other, BedArea(0, 0, 96, 96))

        val planting = checkNotNull(repo.getPlanting(id))
        assertEquals("Under netting", planting.notes)
        assertEquals(packet, planting.seedPacketId)
    }

    @Test
    fun `history shows the bed a planting was moved to`() = runTest {
        val other = repo.addBed("Bed 2", rowCount = 3, columnCount = 3, BedPlacement(6, 0))
        val id = plant(BedArea(0, 0, 96, 96))

        repo.changeArea(id, other, BedArea(0, 0, 96, 96))

        assertEquals(listOf("Bed 2"), repo.observeHistory().first().map { it.bedName })
    }

    @Test
    fun `a move is checked against the plantings of the bed it goes to`() = runTest {
        val other = repo.addBed("Bed 2", rowCount = 3, columnCount = 3, BedPlacement(6, 0))
        val id = plant(BedArea(0, 0, 96, 96))
        val there = repo.plant(
            other,
            BedArea(0, 0, 96, 96),
            "Basil",
            sowing = Sowing.Sown,
            plantCount = null,
            plantedDate = today,
            seedPacketId = null,
            today = today,
        )
        plant(BedArea(96, 0, 96, 96), crop = "Peas")

        val failure = assertFailsWith<AreaOverlapException> { repo.changeArea(id, other, BedArea(0, 0, 96, 96)) }
        repo.changeArea(id, other, BedArea(96, 0, 96, 96))

        assertEquals(listOf(there), failure.plantingIds)
    }

    @Test
    fun `a planting can't move into a removed bed`() = runTest {
        val other = repo.addBed("Bed 2", rowCount = 3, columnCount = 3, BedPlacement(6, 0))
        val gone = repo.plant(
            other,
            BedArea(0, 0, 96, 96),
            "Basil",
            sowing = Sowing.Sown,
            plantCount = null,
            plantedDate = today,
            seedPacketId = null,
            today = today,
        )
        repo.clearSquare(gone, removedDate = today, notes = null)
        repo.removeBed(other, today)
        val id = plant(BedArea(0, 0, 96, 96))

        assertFailsWith<IllegalStateException> { repo.changeArea(id, other, BedArea(0, 0, 96, 96)) }
    }

    private suspend fun update(id: Long, sowing: Sowing, plantCount: Int?) = repo.updatePlanting(
        plantingId = id,
        cropName = "Kale",
        variety = null,
        sowing = sowing,
        plantCount = plantCount,
        plantedDate = today,
        notes = null,
        seedPacketId = null,
        today = today,
    )
}
