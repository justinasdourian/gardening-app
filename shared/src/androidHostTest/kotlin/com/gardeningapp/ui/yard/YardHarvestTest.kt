package com.gardeningapp.ui.yard

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.CelebratedCrop
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.HarvestPlay
import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plantFoot
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.message_crop_cleared
import com.gardeningapp.shared.resources.message_harvest_deleted
import com.gardeningapp.shared.resources.message_harvest_logged
import com.gardeningapp.shared.resources.message_harvest_updated
import com.gardeningapp.testTiming
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.harvests.HarvestSheet
import com.gardeningapp.ui.planting.PlantingOverlay
import java.io.IOException
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class YardHarvestTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val today = LocalDate(2026, 7, 20)
    private val clock = { today }

    private lateinit var repo: GardenRepository
    private lateinit var viewModel: YardViewModel
    private var id = 0L

    @Before
    fun plantLettuce() = runTest {
        repo = GardenRepository(db, preferences)
        repo.markAddBedTipSeen()
        val bedId = repo.addBed("Bed 2", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
        id = repo.plantFoot(bedId, 0, 0, "Lettuce", plantedDate = today.minusDays(60), today = today)
        viewModel =
            YardViewModel(
                repo,
                SeedRepository(db, repo.crops, clock),
                ReminderRepository(db),
                clock,
                AnimationSettings(preferences),
                testTiming(db),
            )
        viewModels.put("yard", viewModel)
        viewModel.uiState.first { it.plantingById(id) != null }
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private suspend fun awaitState(predicate: (YardUiState) -> Boolean) = viewModel.uiState.first(predicate)

    private suspend fun awaitMessage(textRes: StringResource): Message =
        requireNotNull(awaitState { it.message?.textRes == textRes }.message)

    private fun form() = assertIs<HarvestSheet.Open>(viewModel.uiState.value.harvestSheet).form

    private suspend fun openSheet() {
        viewModel.harvests.log(id)
        awaitState { it.harvestSheet is HarvestSheet.Open }
    }

    private suspend fun logged(daysAgo: Long) {
        openSheet()
        viewModel.harvests.changeDate(today.minusDays(daysAgo))
        viewModel.harvests.save()
        awaitState { it.harvestSheet == HarvestSheet.None && it.harvests[id].orEmpty().isNotEmpty() }
    }

    private suspend fun awaitAnimation() = requireNotNull(awaitState { it.animation != null }.animation)

    @Test
    fun `a logged harvest plays its crop from where it grows`() = runTest {
        openSheet()
        viewModel.harvests.save()

        val animation = awaitAnimation()

        assertEquals(HarvestPlay.Basket(1), animation.celebration.play)
        assertEquals(listOf(CelebratedCrop("Lettuce", null)), animation.celebration.crops)
        assertEquals(viewModel.uiState.value.plantingById(id)?.area, animation.area)
    }

    @Test
    fun `clearing with the harvest still plays it, though the planting has gone`() = runTest {
        val area = viewModel.uiState.value.plantingById(id)?.area
        openSheet()
        viewModel.harvests.setClearing(true)
        viewModel.harvests.save()

        val animation = awaitAnimation()

        assertEquals(area, animation.area)
        assertEquals(1, animation.celebration.crops.size)
    }

    @Test
    fun `editing and deleting a harvest play nothing, and Undo ends what is playing`() = runTest {
        logged(daysAgo = 3)
        viewModel.celebrator.finish(awaitAnimation().id)
        val harvest = viewModel.uiState.value.harvests.getValue(id).single()
        viewModel.harvests.edit(harvest)
        viewModel.harvests.changeDetails("Sweet")
        viewModel.harvests.save()
        awaitMessage(Res.string.message_harvest_updated)
        val afterEdit = viewModel.uiState.value.animation
        viewModel.harvests.edit(harvest)
        viewModel.harvests.delete()
        awaitMessage(Res.string.message_harvest_deleted)
        val afterDelete = viewModel.uiState.value.animation
        openSheet()
        viewModel.harvests.save()
        awaitAnimation()

        viewModel.undo(awaitMessage(Res.string.message_harvest_logged))

        assertNull(afterEdit)
        assertNull(afterDelete)
        awaitState { it.animation == null && it.harvests[id] == null }
    }

    @Test
    fun `with the switch off a harvest only says it was logged`() = runTest {
        AnimationSettings(preferences).setHarvestBasketOn(false)
        openSheet()
        viewModel.harvests.save()

        awaitMessage(Res.string.message_harvest_logged)
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.animation)
    }

    @Test
    fun `an animation that can't load still says the harvest was logged`() = runTest {
        val unreadable = object : DataStore<Preferences> by InMemoryPreferences() {
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                throw IOException("Disk full")
        }
        val failing = YardViewModel(
            repo,
            SeedRepository(db, repo.crops, clock),
            ReminderRepository(db),
            clock,
            AnimationSettings(unreadable),
            testTiming(db),
        )
        viewModels.put("failing", failing)
        failing.uiState.first { it.plantingById(id) != null }
        failing.harvests.log(id)
        failing.uiState.first { it.harvestSheet is HarvestSheet.Open }

        failing.harvests.save()
        val state = failing.uiState.first { it.message != null }
        advanceUntilIdle()

        assertEquals(Res.string.message_harvest_logged, state.message?.textRes)
        assertNull(failing.uiState.value.animation)
    }

    @Test
    fun `logging saves the day and her words, starts the harvest and Undo takes it back`() = runTest {
        openSheet()
        val day = form().date
        viewModel.harvests.changeDetails("A big bowl")
        viewModel.harvests.save()
        val message = awaitMessage(Res.string.message_harvest_logged)
        val saved = awaitState { it.harvests[id] != null }.harvests.getValue(id).single()
        viewModel.undo(message)

        assertEquals(today, day)
        assertEquals("A big bowl", saved.details)
        awaitState { it.harvests[id] == null && it.plantingById(id)?.harvestStartedDate == null }
    }

    @Test
    fun `saving with Clear planting on takes the crop out that day and closes its details`() = runTest {
        viewModel.editor.showDetails(id)
        openSheet()
        viewModel.harvests.setClearing(true)
        viewModel.harvests.save()
        val message = awaitMessage(Res.string.message_crop_cleared)
        val cleared = awaitState { it.plantingById(id) == null }
        viewModel.undo(message)

        assertEquals(listOf("Lettuce"), message.args)
        assertEquals(PlantingOverlay.None, cleared.plantingOverlay)
        awaitState { it.plantingById(id) != null && it.harvests[id] == null }
    }

    @Test
    fun `the Clear switch counts as off for a day before a later harvest`() = runTest {
        logged(daysAgo = 1)
        openSheet()
        viewModel.harvests.setClearing(true)
        viewModel.harvests.changeDate(today.minusDays(2))
        viewModel.harvests.save()
        awaitMessage(Res.string.message_harvest_logged)

        val state = awaitState { it.harvests[id]?.size == 2 }
        assertEquals(null, state.plantingById(id)?.removedDate)
    }

    @Test
    fun `editing and deleting a harvest each say so, and deleting asks first`() = runTest {
        logged(daysAgo = 3)
        val harvest = viewModel.uiState.value.harvests.getValue(id).single()

        viewModel.harvests.edit(harvest)
        awaitState { it.harvestSheet is HarvestSheet.Open }
        viewModel.harvests.changeDetails("Sweet")
        viewModel.harvests.save()
        awaitMessage(Res.string.message_harvest_updated)
        // The list is read separately from the banner, so wait for it too.
        awaitState { it.harvests[id]?.single()?.details == "Sweet" }
        viewModel.harvests.edit(harvest)
        viewModel.harvests.askDelete()
        val asking = awaitState { (it.harvestSheet as? HarvestSheet.Open)?.isConfirmingDelete == true }
        viewModel.harvests.delete()
        awaitMessage(Res.string.message_harvest_deleted)

        assertEquals("Sweet", asking.harvests.getValue(id).single().details)
        awaitState { it.harvests[id] == null && it.plantingById(id)?.harvestStartedDate == null }
    }

    @Test
    fun `clearing starts from her last harvest`() = runTest {
        logged(daysAgo = 3)

        viewModel.editor.showDetails(id)
        viewModel.editor.startClearing()

        val clear = awaitState { it.plantingOverlay is PlantingOverlay.Clear }.plantingOverlay
        assertEquals(today.minusDays(3), assertIs<PlantingOverlay.Clear>(clear).earliestDate)
    }
}
