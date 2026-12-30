package com.gardeningapp.data

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Removing a garden with its history, undoing a bed's move, and what stays inside one garden. */
@RunWith(RobolectricTestRunner::class)
class GardenChangesTest : DatabaseTestBase() {
    private val april = LocalDate(2026, 4, 15)
    private val july = LocalDate(2026, 7, 20)

    private lateinit var repo: GardenRepository
    private lateinit var gardens: GardenList
    private var plot = 0L
    private var bed = 0L

    @Before
    fun createGardens() = runTest {
        repo = GardenRepository(db, preferences)
        gardens = repo.gardens
        bed = repo.addBed("Herbs", 4, 4, BedPlacement(0, 0))
        plot = gardens.add("Plot")
    }

    private suspend fun mine(): Long = gardens.all.first().first().id

    @Test
    fun `removing a garden with its history leaves nothing of it`() = runTest {
        gardens.show(plot)
        val there = repo.addBed("Far", 4, 4, BedPlacement(0, 0))
        val planting = repo.plantFoot(there, 0, 0, "Bean", plantedDate = april)
        repo.harvests.log(planting, july, details = null, today = july)
        repo.plantFoot(bed, 0, 0, "Kale", plantedDate = april)

        gardens.remove(plot, july, deletesHistory = true)

        assertNull(db.gardenDao().getById(plot))
        assertNull(db.bedDao().getById(there))
        assertNull(repo.getPlanting(planting))
        assertEquals(listOf("Kale"), repo.observeHistory().first().map { it.planting.cropName })
    }

    @Test
    fun `history says which garden a planting was in, removed or not`() = runTest {
        gardens.show(plot)
        val there = repo.addBed("Far", 4, 4, BedPlacement(0, 0))
        repo.plantFoot(there, 0, 0, "Bean", plantedDate = april)

        gardens.remove(plot, july)

        val entry = repo.observeHistory().first().single()
        assertEquals("Plot" to true, entry.gardenName to entry.isGardenRemoved)
    }

    @Test
    fun `a move can't be undone once the garden it came from is removed`() = runTest {
        val move = gardens.moveBed(bed, plot)
        gardens.remove(move.fromGardenId, july)

        assertFailsWith<IllegalStateException> { gardens.undoMove(move) }

        assertEquals(plot, db.bedDao().getById(bed)?.gardenId)
    }

    @Test
    fun `a move can't be undone once its bed was deleted with its new garden`() = runTest {
        val move = gardens.moveBed(bed, plot)
        gardens.remove(plot, july)

        assertFailsWith<IllegalStateException> { gardens.undoMove(move) }

        assertNull(db.bedDao().getById(bed))
    }

    @Test
    fun `undoing a move keeps a turn and a new name made since`() = runTest {
        val move = gardens.moveBed(bed, plot)
        gardens.show(plot)
        repo.renameBed(bed, "Peppers")
        repo.placeBed(bed, BedPlacement(3, 3, quarterTurns = 1))

        gardens.undoMove(move)

        val back = assertNotNull(db.bedDao().getById(bed))
        assertEquals("Peppers" to 1, back.name to back.quarterTurns)
        assertEquals(0 to 0, back.yardX to back.yardY)
    }

    @Test
    fun `undoing a move gives back the name the move took`() = runTest {
        gardens.show(plot)
        repo.addBed("Herbs", 1, 1, BedPlacement(10, 10))
        val move = gardens.moveBed(bed, plot)
        assertTrue(move.newName != move.oldName)

        gardens.undoMove(move)

        assertEquals("Herbs", db.bedDao().getById(bed)?.name)
    }

    @Test
    fun `a planting can't be dragged into another garden's bed`() = runTest {
        val planting = repo.plantFoot(bed, 0, 0, "Kale", plantedDate = april)
        gardens.show(plot)
        val there = repo.addBed("Far", 4, 4, BedPlacement(0, 0))

        assertFailsWith<IllegalArgumentException> { repo.changeArea(planting, there, BedArea.foot(0, 0)) }

        assertEquals(bed, repo.getPlanting(planting)?.bedId)
    }

    @Test
    fun `saving one garden's ZIP code leaves the others`() = runTest {
        gardens.setZone("7b", "37206")

        gardens.setGardenZone(plot, "9a", "33101")

        val (first, second) = gardens.all.first()
        assertEquals("37206" to "7b", first.zipCode to first.zone)
        assertEquals("33101" to "9a", second.zipCode to second.zone)
        assertEquals(mine(), first.id)
    }
}
