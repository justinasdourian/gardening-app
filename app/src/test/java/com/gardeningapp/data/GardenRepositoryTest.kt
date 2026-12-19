package com.gardeningapp.data

import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GardenRepositoryTest : DatabaseTestBase() {
    private val april = LocalDate.of(2026, 4, 15)
    private val july = LocalDate.of(2026, 7, 20)

    private lateinit var repo: GardenRepository
    private lateinit var bed: Bed

    @Before
    fun createRepository() = runTest {
        repo = GardenRepository(db, preferences)
        val bedId = repo.addBed("Bed 1", 8, 4, BedPlacement(0, 0))
        bed = repo.observeYard().first().single { it.id == bedId }
    }

    private suspend fun plant(
        row: Int = 0,
        column: Int = 0,
        crop: String = "Kale",
        variety: String? = null,
        plantCount: Int = 1,
        on: LocalDate = april,
    ): Long = repo.plantFoot(bed.id, row, column, crop, variety, plantCount, on, seedPacketId = null)

    private suspend fun activePlantings(): List<Planting> = repo.observeActivePlantings(bed.id).first()

    @Test
    fun `a planted square shows up as active with cleaned names`() = runTest {
        plant(row = 1, column = 2, crop = " Tomato ", variety = "Cherokee  Purple", plantCount = 2)

        val planting = activePlantings().single()
        assertEquals(BedArea.foot(row = 1, column = 2), planting.area)
        assertEquals(Sowing.Planted, planting.sowing)
        assertEquals("Tomato", planting.cropName)
        assertEquals("Cherokee Purple", planting.variety)
        assertEquals(2, planting.plantCount)
        assertEquals(april, planting.plantedDate)
        assertNull(planting.removedDate)
    }

    @Test
    fun `plant count defaults to one and a blank variety is stored as null`() = runTest {
        val id = repo.plantFoot(
            bed.id,
            0,
            0,
            cropName = "Basil",
            variety = "  ",
            plantedDate = april,
            seedPacketId = null,
        )

        val planting = repo.getPlanting(id)!!
        assertEquals(1, planting.plantCount)
        assertNull(planting.variety)
    }

    @Test
    fun `planting on an occupied foot fails`() = runTest {
        plant(crop = "Basil")

        assertFailsWith<AreaOverlapException> { plant(crop = "Kale") }
    }

    @Test
    fun `clearing a square keeps its history and frees it`() = runTest {
        val lettuce = plant(row = 3, column = 1, crop = "Lettuce")

        repo.clearSquare(lettuce, removedDate = july, notes = null)
        plant(row = 3, column = 1, crop = "Garlic", on = july)

        assertEquals(july, repo.getPlanting(lettuce)!!.removedDate)
        val history = repo.historyAt(bed.id, row = 3, column = 1)
        assertEquals(listOf("Garlic", "Lettuce"), history.map { it.cropName })
        assertEquals(listOf(true, false), history.map { it.isActive })
    }

    @Test
    fun `clearing before the planted date or clearing twice fails`() = runTest {
        val peas = plant(crop = "Peas", on = july)

        assertFailsWith<IllegalArgumentException> { repo.clearSquare(peas, removedDate = april, notes = null) }
        repo.clearSquare(peas, removedDate = july, notes = null)
        assertFailsWith<IllegalArgumentException> { repo.clearSquare(peas, removedDate = july, notes = null) }
    }

    @Test
    fun `crop names match case-insensitively and keep the first spelling`() = runTest {
        plant(column = 0, crop = "Tomato")
        plant(column = 1, crop = "  tomato ")
        plant(column = 2, crop = "TOMATO")

        assertEquals(setOf("Tomato"), activePlantings().map { it.cropName }.toSet())
        assertEquals(listOf("Tomato"), repo.crops.suggestCrops("to").map { it.name })
    }

    @Test
    fun `crop suggestions match the prefix and skip crops no longer used`() = runTest {
        val typo = plant(column = 0, crop = "Tomatillo")
        plant(column = 1, crop = "Tomato")
        plant(column = 2, crop = "Basil")
        assertEquals(listOf("Tomatillo", "Tomato"), repo.crops.suggestCrops("TOM").map { it.name })

        repo.updatePlanting(
            typo,
            cropName = "Thyme",
            variety = null,
            sowing = Sowing.Planted,
            plantCount = 1,
            plantedDate = april,
            notes = null,
            seedPacketId = null,
        )

        assertEquals(listOf("Tomato"), repo.crops.suggestCrops("tom").map { it.name })
        assertTrue(repo.crops.suggestCrops("%").isEmpty())
    }

    @Test
    fun `variety suggestions are scoped to the crop and deduplicated`() = runTest {
        plant(column = 0, crop = "Tomato", variety = "Cherokee Purple")
        plant(column = 1, crop = "tomato", variety = "cherokee purple")
        plant(column = 2, crop = "Tomato", variety = "Sungold")
        plant(column = 3, crop = "Pepper", variety = "Carmen")

        assertEquals(2, repo.crops.suggestVarieties("TOMATO", prefix = "").size)
        assertEquals(listOf("Sungold"), repo.crops.suggestVarieties("Tomato", prefix = "sun"))
        assertTrue(repo.crops.suggestVarieties("Squash", prefix = "").isEmpty())
    }

    @Test
    fun `editing changes crop, variety, count and date but not the square`() = runTest {
        val id = plant(row = 5, column = 3, crop = "Carot", on = july)

        repo.updatePlanting(
            id,
            cropName = "Carrot",
            variety = "Nantes",
            sowing = Sowing.Planted,
            plantCount = 16,
            plantedDate = april,
            notes = null,
            seedPacketId = null,
        )

        val planting = repo.getPlanting(id)!!
        assertEquals("Carrot", planting.cropName)
        assertEquals("Nantes", planting.variety)
        assertEquals(16, planting.plantCount)
        assertEquals(april, planting.plantedDate)
        assertEquals(BedArea.foot(row = 5, column = 3), planting.area)
    }

    @Test
    fun `a future planted date is stored as is and counts as active`() = runTest {
        val nextSpring = LocalDate.of(2027, 3, 1)

        val id = plant(crop = "Spinach", on = nextSpring)

        assertEquals(nextSpring, repo.getPlanting(id)!!.plantedDate)
        assertEquals(1, activePlantings().size)
    }

    @Test
    fun `invalid input is rejected and nothing is planted`() = runTest {
        assertFailsWith<IllegalArgumentException> { plant(row = 8) }
        assertFailsWith<IllegalArgumentException> { plant(column = 4) }
        assertFailsWith<IllegalArgumentException> { plant(row = -1) }
        assertFailsWith<IllegalArgumentException> { plant(crop = "   ") }
        assertFailsWith<IllegalArgumentException> { plant(plantCount = 0) }
        assertFailsWith<IllegalArgumentException> {
            repo.plantFoot(
                bedId = 999,
                row = 0,
                column = 0,
                cropName = "Kale",
                plantedDate = april,
                seedPacketId = null,
            )
        }

        assertTrue(activePlantings().isEmpty())
    }
}
