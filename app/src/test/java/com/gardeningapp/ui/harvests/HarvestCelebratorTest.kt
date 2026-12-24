package com.gardeningapp.ui.harvests

import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.HarvestRepository
import com.gardeningapp.data.plantFoot
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HarvestCelebratorTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val today = LocalDate(2026, 7, 20)

    @Test
    fun `a database that can't be read plays nothing and keeps the harvest`() = runTest {
        val garden = GardenRepository(db, preferences)
        val bedId = garden.addBed("Bed 1", 8, 4, BedPlacement(0, 0))
        val id = garden.plantFoot(bedId, 0, 0, "Lettuce", plantedDate = today, today = today)
        val harvests = HarvestRepository(db)
        harvests.log(id, today, null, today)
        val planting = garden.observeYardPlantings().first().single()
        // Stands in for whatever a phone's database throws: the table the basket reads is gone.
        db.openHelper.writableDatabase.execSQL("ALTER TABLE crops RENAME TO crops_gone")
        val scope = CoroutineScope(Dispatchers.Main + Job())
        val celebrator = HarvestCelebrator(harvests, AnimationSettings(preferences), scope)

        celebrator.celebrate(planting)
        scope.coroutineContext[Job]?.children?.toList()?.joinAll()

        assertNull(celebrator.animation.value)
        assertEquals(1, db.harvestDao().count())
    }
}
