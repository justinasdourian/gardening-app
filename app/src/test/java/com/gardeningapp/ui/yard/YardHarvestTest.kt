package com.gardeningapp.ui.yard

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.R
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.plantFoot
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.harvests.HarvestSheet
import com.gardeningapp.ui.planting.PlantingOverlay
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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
    private val today = LocalDate.of(2026, 7, 20)
    private val clock = Clock.fixed(today.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)

    private lateinit var repo: GardenRepository
    private lateinit var viewModel: YardViewModel
    private var id = 0L

    @Before
    fun plantLettuce() = runTest {
        repo = GardenRepository(db, preferences)
        repo.markAddBedTipSeen()
        val bedId = repo.addBed("Bed 2", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
        id = repo.plantFoot(bedId, 0, 0, "Lettuce", plantedDate = today.minusDays(60), today = today)
        viewModel = YardViewModel(repo, SeedRepository(db, repo.crops, clock), ReminderRepository(db), clock)
        viewModels.put("yard", viewModel)
        viewModel.uiState.first { it.plantingById(id) != null }
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private suspend fun awaitState(predicate: (YardUiState) -> Boolean) = viewModel.uiState.first(predicate)

    private suspend fun awaitMessage(textRes: Int): Message =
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

    @Test
    fun `logging saves the day and her words, starts the harvest and Undo takes it back`() = runTest {
        openSheet()
        val day = form().date
        viewModel.harvests.changeDetails("A big bowl")
        viewModel.harvests.save()
        val message = awaitMessage(R.string.message_harvest_logged)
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
        val message = awaitMessage(R.string.message_crop_cleared)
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
        awaitMessage(R.string.message_harvest_logged)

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
        awaitMessage(R.string.message_harvest_updated)
        // The list is read separately from the banner, so wait for it too.
        awaitState { it.harvests[id]?.single()?.details == "Sweet" }
        viewModel.harvests.edit(harvest)
        viewModel.harvests.askDelete()
        val asking = awaitState { (it.harvestSheet as? HarvestSheet.Open)?.isConfirmingDelete == true }
        viewModel.harvests.delete()
        awaitMessage(R.string.message_harvest_deleted)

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
