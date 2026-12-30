package com.gardeningapp.data

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BedManagementTest : DatabaseTestBase() {
    private val today = LocalDate(2026, 12, 5)
    private lateinit var repo: GardenRepository

    @Before
    fun createRepository() {
        repo = GardenRepository(db, preferences)
    }

    private suspend fun addBed(x: Int = 0, y: Int = 0, rows: Int = 4, columns: Int = 4, turns: Int = 0): Long =
        repo.addBed("Bed at $x,$y", rows, columns, BedPlacement(x, y, turns))

    private suspend fun plantIn(bedId: Long, row: Int = 0, column: Int = 0): Long =
        repo.plantFoot(bedId, row, column, "Kale", null, 1, today, seedPacketId = null)

    private suspend fun yard(): List<Bed> = repo.observeYard().first()

    @Test
    fun `a new yard is empty`() = runTest {
        assertTrue(yard().isEmpty())
    }

    @Test
    fun `adding a bed puts it on the map with its size and placement`() = runTest {
        repo.addBed("  Herbs ", 3, 6, BedPlacement(-2, 5, 1))

        val bed = yard().single()
        assertEquals(Bed(bed.id, "Herbs", 3, 6, BedPlacement(-2, 5, 1), gardenId = bed.gardenId), bed)
        assertEquals(YardRect(-2, 5, 1, 11), bed.footprint)
    }

    @Test
    fun `sizes outside 1 to 10 and blank names are rejected`() = runTest {
        assertFailsWith<IllegalArgumentException> { addBed(rows = 0) }
        assertFailsWith<IllegalArgumentException> { addBed(columns = 11) }
        assertFailsWith<IllegalArgumentException> { repo.addBed("  ", 4, 4, BedPlacement(0, 0)) }
    }

    @Test
    fun `the 21st active bed is rejected but archived beds do not count`() = runTest {
        val ids = (0 until 20).map { addBed(x = it * 5) }
        assertFailsWith<BedLimitException> { addBed(x = 200) }

        plantIn(ids.first())
        repo.clearSquare(repo.observeAllPlantings().first().single().id, today, notes = null)
        repo.removeBed(ids.first(), today)

        addBed(x = 200)
        assertEquals(20, yard().size)
    }

    @Test
    fun `beds can't overlap on add, move or rotate but can sit flush`() = runTest {
        val first = addBed(rows = 8, columns = 4)

        assertFailsWith<BedOverlapException> { addBed(x = 3) }
        val flush = addBed(x = 4)
        assertFailsWith<BedOverlapException> { repo.placeBed(flush, BedPlacement(2, 0)) }
        assertFailsWith<BedOverlapException> { repo.placeBed(first, BedPlacement(0, 0, 1)) }
        repo.placeBed(flush, BedPlacement(10, 10, 1))
        assertEquals(BedPlacement(10, 10, 1), yard().single { it.id == flush }.placement)
    }

    @Test
    fun `a bed can be placed on its own footprint`() = runTest {
        val id = addBed()

        repo.placeBed(id, BedPlacement(1, 1))

        assertEquals(BedPlacement(1, 1), yard().single().placement)
    }

    @Test
    fun `an archived bed takes no space`() = runTest {
        val old = addBed()
        plantIn(old)
        repo.clearSquare(repo.observeAllPlantings().first().single().id, today, notes = null)
        repo.removeBed(old, today)

        addBed()

        assertEquals(1, yard().size)
    }

    @Test
    fun `two active beds can't share a name, ignoring case`() = runTest {
        repo.addBed("Herbs", 4, 4, BedPlacement(0, 0))
        val other = repo.addBed("Salad", 4, 4, BedPlacement(10, 0))

        assertFailsWith<BedNameTakenException> { repo.addBed("  herbs ", 4, 4, BedPlacement(20, 0)) }
        assertFailsWith<BedNameTakenException> { repo.renameBed(other, "HERBS") }
        repo.renameBed(other, "salad")
        assertEquals(listOf("Herbs", "salad"), yard().map { it.name })
    }

    @Test
    fun `an archived bed's name can be used again`() = runTest {
        val old = repo.addBed("Herbs", 4, 4, BedPlacement(0, 0))
        repo.clearSquare(plantIn(old), today, notes = null)
        repo.removeBed(old, today)

        repo.addBed("Herbs", 4, 4, BedPlacement(0, 0))

        assertEquals(listOf("Herbs"), yard().map { it.name })
    }

    @Test
    fun `renaming trims and rejects blank names`() = runTest {
        val id = addBed()

        repo.renameBed(id, "  Salad  bed ")

        assertEquals("Salad bed", yard().single().name)
        assertFailsWith<IllegalArgumentException> { repo.renameBed(id, " ") }
    }

    @Test
    fun `an empty bed with no history is deleted`() = runTest {
        val id = addBed()

        assertEquals(BedRemoval.Deleted, repo.removeBed(id, today))

        assertTrue(yard().isEmpty())
    }

    @Test
    fun `a bed with history is archived and leaves the yard flows`() = runTest {
        val id = addBed()
        val planting = plantIn(id)
        repo.clearSquare(planting, today, notes = null)

        assertEquals(BedRemoval.Archived, repo.removeBed(id, today))

        assertTrue(yard().isEmpty())
        assertTrue(repo.observeAllPlantings().first().isEmpty())
        assertEquals(1, repo.historyAt(id, 0, 0).size)
    }

    @Test
    fun `a cleared planting still counts as history`() = runTest {
        val id = addBed()
        assertFalse(repo.hasPlantingHistory(id))

        repo.clearSquare(plantIn(id), today, notes = null)

        assertTrue(repo.hasPlantingHistory(id))
    }

    @Test
    fun `active and planned plantings block removal and name their plantings`() = runTest {
        val id = addBed()
        val growing = plantIn(id, row = 1, column = 2)
        val planned = repo.plantFoot(id, 3, 0, "Peas", null, 1, today.plusDays(30), seedPacketId = null, today = today)

        val failure = assertFailsWith<BedNotEmptyException> { repo.removeBed(id, today) }

        assertEquals(listOf(growing, planned), failure.plantingIds)
        assertEquals(1, yard().size)
    }

    @Test
    fun `an archived bed can't be planted, moved, renamed or removed again`() = runTest {
        val id = addBed()
        repo.clearSquare(plantIn(id), today, notes = null)
        repo.removeBed(id, today)

        assertFailsWith<IllegalStateException> { plantIn(id) }
        assertFailsWith<IllegalStateException> { repo.placeBed(id, BedPlacement(5, 5)) }
        assertFailsWith<IllegalStateException> { repo.renameBed(id, "Back") }
        assertFailsWith<IllegalStateException> { repo.removeBed(id, today) }
    }

    @Test
    fun `yard plantings cover every active bed in one flow`() = runTest {
        val a = addBed()
        val b = addBed(x = 10)
        plantIn(a)
        plantIn(b, row = 1)

        assertEquals(setOf(a, b), repo.observeAllPlantings().first().map { it.bedId }.toSet())
    }

    @Test
    fun `default names use the lowest number no active bed has`() = runTest {
        assertEquals("Bed 1", repo.nextDefaultBedName())
        repo.addBed("Bed 1", 4, 4, BedPlacement(0, 0))
        repo.addBed("Bed 2", 4, 4, BedPlacement(10, 0))
        val third = repo.addBed("Bed 3", 4, 4, BedPlacement(20, 0))
        assertEquals("Bed 4", repo.nextDefaultBedName())

        repo.removeBed(third, today)

        assertEquals("Bed 3", repo.nextDefaultBedName())
    }

    @Test
    fun `an open placement never overlaps an existing bed`() = runTest {
        addBed(rows = 8, columns = 4)

        val placement = repo.findOpenPlacement(rowCount = 8, columnCount = 4, near = YardCell(2, 4))

        repo.addBed("Next", 8, 4, placement)
        assertEquals(2, yard().size)
    }
}
