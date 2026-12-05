package com.gardeningapp.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class GardenRepositoryTest : DatabaseTestBase() {
    private lateinit var repo: GardenRepository
    private val april = LocalDate.of(2026, 4, 15)
    private val july = LocalDate.of(2026, 7, 20)

    @Before
    fun createRepository() {
        repo = GardenRepository(db)
    }

    private inline fun <reified T : Throwable> assertFails(block: () -> Unit) {
        try {
            block()
        } catch (e: Throwable) {
            assertTrue("Expected ${T::class.simpleName}, got $e", e is T)
            return
        }
        throw AssertionError("Expected ${T::class.simpleName}")
    }

    @Test
    fun defaultBedIsFourColumnsByEightRowsAndCreatedOnce() = runTest {
        val first = repo.getOrCreateDefaultBed()
        val second = repo.getOrCreateDefaultBed()
        assertEquals(first, second)
        assertEquals(4, first.columns)
        assertEquals(8, first.rows)
    }

    @Test
    fun plantedSquareShowsUpAsActive() = runTest {
        val bed = repo.getOrCreateDefaultBed()
        repo.plant(bed.id, row = 1, column = 2, cropName = " Tomato ", variety = "Cherokee Purple",
            plantCount = 2, plantedDate = april)

        val active = repo.observeActivePlantings(bed.id).first()
        assertEquals(1, active.size)
        with(active.single()) {
            assertEquals(1, row)
            assertEquals(2, column)
            assertEquals("Tomato", cropName)
            assertEquals("Cherokee Purple", variety)
            assertEquals(2, plantCount)
            assertEquals(april, plantedDate)
            assertNull(removedDate)
        }
    }

    @Test
    fun defaultsAreOnePlantAndNoVariety() = runTest {
        val bed = repo.getOrCreateDefaultBed()
        val id = repo.plant(bed.id, 0, 0, cropName = "Basil", variety = "  ", plantedDate = april)
        val planting = repo.getPlanting(id)!!
        assertEquals(1, planting.plantCount)
        assertNull(planting.variety)
    }

    @Test
    fun plantingAnOccupiedSquareFails() = runTest {
        val bed = repo.getOrCreateDefaultBed()
        repo.plant(bed.id, 0, 0, cropName = "Basil", plantedDate = april)
        assertFails<SquareOccupiedException> {
            repo.plant(bed.id, 0, 0, cropName = "Kale", plantedDate = april)
        }
    }

    @Test
    fun clearingKeepsHistoryAndFreesTheSquare() = runTest {
        val bed = repo.getOrCreateDefaultBed()
        val first = repo.plant(bed.id, 3, 1, cropName = "Lettuce", plantedDate = april)
        repo.clearSquare(first, removedDate = july)

        assertTrue(repo.observeActivePlantings(bed.id).first().isEmpty())
        assertEquals(july, repo.getPlanting(first)!!.removedDate)

        repo.plant(bed.id, 3, 1, cropName = "Garlic", plantedDate = july)
        val history = repo.getSquareHistory(bed.id, 3, 1)
        assertEquals(listOf("Garlic", "Lettuce"), history.map { it.cropName })
        assertEquals(listOf(true, false), history.map { it.isActive })
    }

    @Test
    fun clearingTwiceOrBeforePlantingFails() = runTest {
        val bed = repo.getOrCreateDefaultBed()
        val id = repo.plant(bed.id, 0, 0, cropName = "Peas", plantedDate = july)
        assertFails<IllegalArgumentException> { repo.clearSquare(id, removedDate = april) }
        repo.clearSquare(id, removedDate = july)
        assertFails<IllegalArgumentException> { repo.clearSquare(id, removedDate = july) }
    }

    @Test
    fun cropNamesMatchCaseInsensitivelyAndKeepFirstSpelling() = runTest {
        val bed = repo.getOrCreateDefaultBed()
        repo.plant(bed.id, 0, 0, cropName = "Tomato", plantedDate = april)
        repo.plant(bed.id, 0, 1, cropName = "  tomato ", plantedDate = april)
        repo.plant(bed.id, 0, 2, cropName = "TOMATO", plantedDate = april)

        val active = repo.observeActivePlantings(bed.id).first()
        assertEquals(setOf("Tomato"), active.map { it.cropName }.toSet())
        assertEquals(listOf("Tomato"), repo.suggestCropNames("to"))
    }

    @Test
    fun cropSuggestionsMatchPrefixAndSkipUnusedCrops() = runTest {
        val bed = repo.getOrCreateDefaultBed()
        val id = repo.plant(bed.id, 0, 0, cropName = "Tomatillo", plantedDate = april)
        repo.plant(bed.id, 0, 1, cropName = "Tomato", plantedDate = april)
        repo.plant(bed.id, 0, 2, cropName = "Basil", plantedDate = april)
        assertEquals(listOf("Tomatillo", "Tomato"), repo.suggestCropNames("TOM"))

        // Correcting a typo leaves the old crop unused, so it stops being suggested.
        repo.updatePlanting(id, cropName = "Thyme", variety = null, plantCount = 1, plantedDate = april)
        assertEquals(listOf("Tomato"), repo.suggestCropNames("tom"))
        assertTrue(repo.suggestCropNames("%").isEmpty())
    }

    @Test
    fun varietySuggestionsAreScopedToTheCrop() = runTest {
        val bed = repo.getOrCreateDefaultBed()
        repo.plant(bed.id, 0, 0, cropName = "Tomato", variety = "Cherokee Purple", plantedDate = april)
        repo.plant(bed.id, 0, 1, cropName = "tomato", variety = "cherokee purple", plantedDate = april)
        repo.plant(bed.id, 0, 2, cropName = "Tomato", variety = "Sungold", plantedDate = april)
        repo.plant(bed.id, 0, 3, cropName = "Pepper", variety = "Carmen", plantedDate = april)

        val all = repo.suggestVarieties("TOMATO", prefix = "")
        assertEquals(2, all.size)
        assertEquals(listOf("Sungold"), repo.suggestVarieties("Tomato", prefix = "sun"))
        assertTrue(repo.suggestVarieties("Squash", prefix = "").isEmpty())
    }

    @Test
    fun editingFixesCropDateAndCount() = runTest {
        val bed = repo.getOrCreateDefaultBed()
        val id = repo.plant(bed.id, 5, 3, cropName = "Carot", plantedDate = july)
        repo.updatePlanting(id, cropName = "Carrot", variety = "Nantes", plantCount = 16, plantedDate = april)

        val planting = repo.getPlanting(id)!!
        assertEquals("Carrot", planting.cropName)
        assertEquals("Nantes", planting.variety)
        assertEquals(16, planting.plantCount)
        assertEquals(april, planting.plantedDate)
        assertEquals(5 to 3, planting.row to planting.column)
    }

    @Test
    fun futurePlantedDateIsStoredAsIs() = runTest {
        val bed = repo.getOrCreateDefaultBed()
        val future = LocalDate.of(2027, 3, 1)
        val id = repo.plant(bed.id, 7, 3, cropName = "Spinach", plantedDate = future)
        assertEquals(future, repo.getPlanting(id)!!.plantedDate)
        assertNotNull(repo.observeActivePlantings(bed.id).first().singleOrNull())
    }

    @Test
    fun invalidInputIsRejected() = runTest {
        val bed = repo.getOrCreateDefaultBed()
        assertFails<IllegalArgumentException> { repo.plant(bed.id, 8, 0, cropName = "Kale", plantedDate = april) }
        assertFails<IllegalArgumentException> { repo.plant(bed.id, 0, 4, cropName = "Kale", plantedDate = april) }
        assertFails<IllegalArgumentException> { repo.plant(bed.id, -1, 0, cropName = "Kale", plantedDate = april) }
        assertFails<IllegalArgumentException> { repo.plant(bed.id, 0, 0, cropName = "   ", plantedDate = april) }
        assertFails<IllegalArgumentException> {
            repo.plant(bed.id, 0, 0, cropName = "Kale", plantCount = 0, plantedDate = april)
        }
        assertFails<IllegalArgumentException> { repo.plant(999, 0, 0, cropName = "Kale", plantedDate = april) }
        assertTrue(repo.observeActivePlantings(bed.id).first().isEmpty())
    }
}
