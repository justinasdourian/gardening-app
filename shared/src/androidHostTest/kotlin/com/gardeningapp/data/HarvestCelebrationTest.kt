package com.gardeningapp.data

import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HarvestCelebrationTest : DatabaseTestBase() {
    private val today = LocalDate(2026, 7, 20)
    private val planted = today.minusDays(60)
    private lateinit var garden: GardenRepository
    private lateinit var harvests: HarvestRepository
    private lateinit var undos: UndoRepository
    private var bedId = 0L
    private var tomato = 0L
    private var basil = 0L

    @Before
    fun plant() = runTest {
        garden = GardenRepository(db, preferences)
        harvests = HarvestRepository(db)
        undos = UndoRepository(db)
        bedId = garden.addBed("Bed 1", 8, 4, BedPlacement(0, 0))
        tomato = garden.plantFoot(bedId, 0, 0, "Tomato", "Sungold", plantedDate = planted, today = today)
        basil = garden.plantFoot(bedId, 0, 1, "Basil", plantedDate = planted, today = today)
    }

    private suspend fun log(id: Long, date: LocalDate = today) = harvests.log(id, date, null, today)

    private suspend fun crops() = harvests.latestCelebration(SEED)?.crops?.map { it.cropName }

    @Test
    fun `nothing plays before the first harvest`() = runTest {
        assertNull(harvests.latestCelebration(SEED))
    }

    @Test
    fun `the first harvest starts a basket with its crop and variety`() = runTest {
        log(tomato)

        val celebration = harvests.latestCelebration(SEED)

        assertEquals(HarvestPlay.Basket(1), celebration?.play)
        assertEquals(listOf(CelebratedCrop("Tomato", "Sungold")), celebration?.crops)
    }

    @Test
    fun `the basket holds harvests in the order she logged them, whatever their days`() = runTest {
        log(tomato, today)
        log(basil, today.minusDays(9))
        log(tomato, today.minusDays(30))

        assertEquals(listOf("Tomato", "Basil", "Tomato"), crops())
    }

    @Test
    fun `the basket shows a crop's new name after it is renamed`() = runTest {
        log(basil)
        val cropId = requireNotNull(db.plantingDao().getById(basil)).cropId

        garden.crops.renameCrop(cropId, "Thai basil")

        assertEquals(listOf("Thai basil"), crops())
    }

    @Test
    fun `a pop draws only the new crop`() = runTest {
        repeat(BASKET_SIZE) { log(tomato) }
        log(basil)

        val celebration = harvests.latestCelebration(SEED)

        assertEquals(HarvestPlay.Pop(1), celebration?.play)
        assertEquals(listOf(CelebratedCrop("Basil", null)), celebration?.crops)
    }

    @Test
    fun `cleared plantings and removed beds stay in the basket`() = runTest {
        harvests.logAndClear(tomato, today, null, today)
        harvests.logAndClear(basil, today, null, today)
        garden.removeBed(bedId, today)

        assertEquals(listOf("Tomato", "Basil"), crops())
    }

    @Test
    fun `a deleted harvest drops the oldest crop, and Undo brings it back`() = runTest {
        repeat(BASKET_SIZE + 2) { log(basil) }
        log(tomato)
        val before = harvests.latestCelebration(SEED)
        val oldest = db.harvestDao().getForPlanting(basil).first().id

        val undo = harvests.delete(oldest)
        val after = harvests.latestCelebration(SEED)
        undos.undo(undo)

        assertEquals(HarvestPlay.Pop(3), before?.play)
        assertEquals(HarvestPlay.Pop(2), after?.play)
        assertEquals(before, harvests.latestCelebration(SEED))
    }

    @Test
    fun `logging again after Undo plays the same at the edges of a basket`() = runTest {
        for (place in 1..21) {
            val undo = log(tomato)
            val first = harvests.latestCelebration(SEED)
            if (place !in listOf(10, 11, 20, 21)) continue

            undos.undo(undo)
            log(tomato)

            assertEquals(first, harvests.latestCelebration(SEED), "place $place")
        }
    }

    private companion object {
        const val SEED = 6L
    }
}
