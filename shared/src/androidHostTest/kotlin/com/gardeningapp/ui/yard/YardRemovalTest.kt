package com.gardeningapp.ui.yard

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plantFoot
import com.gardeningapp.data.plusDays
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.message_bed_removed
import com.gardeningapp.testTiming
import com.gardeningapp.ui.components.Message
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class YardRemovalTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()

    private val today = LocalDate(2026, 12, 5)
    private val clock = { today }

    private lateinit var repo: GardenRepository
    private lateinit var viewModel: YardViewModel
    private var bedId = 0L

    @Before
    fun createViewModel() = runTest {
        repo = GardenRepository(db, preferences)
        // The first-bed tip posts a message at a random moment, which these tests would read as the removal note.
        repo.markAddBedTipSeen()
        bedId = repo.addBed("Bed 1", rowCount = 4, columnCount = 4, placement = BedPlacement(0, 0))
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
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private suspend fun awaitState(predicate: (YardUiState) -> Boolean): YardUiState =
        viewModel.uiState.first(predicate)

    private suspend fun startRemovingBed(): YardUiState {
        awaitState { it.beds.isNotEmpty() }
        viewModel.editBed(bedId)
        viewModel.removeBed()
        return awaitState { it.overlay is Overlay.RemoveBed || it.overlay is Overlay.RemoveBlocked }
    }

    private suspend fun plant(row: Int, column: Int, plantedDate: LocalDate = today.minusDays(10)): Long {
        val id = repo.plantFoot(
            bedId,
            row,
            column,
            "Garlic",
            variety = null,
            plantCount = 1,
            plantedDate = plantedDate,
            seedPacketId = null,
            today = today,
        )
        awaitState { state -> state.plantings[bedId].orEmpty().any { it.id == id } }
        return id
    }

    @Test
    fun `removing a bed that never had a crop deletes it after asking`() = runTest {
        val asked = startRemovingBed()
        assertEquals(Overlay.RemoveBed(bedId, hasHistory = false), asked.overlay)

        viewModel.confirmRemoving()

        val state = awaitState { it.beds.isEmpty() && it.message != null }
        assertEquals(YardMode.Garden, state.mode)
        assertEquals(Overlay.None, state.overlay)
        assertEquals(Message(Res.string.message_bed_removed, listOf("Bed 1")), state.message)
    }

    @Test
    fun `removing a bed with history archives it and says the history is kept`() = runTest {
        repo.clearSquare(plant(0, 0), today, notes = null)
        awaitState { it.plantings.isEmpty() }
        val asked = startRemovingBed()
        assertEquals(Overlay.RemoveBed(bedId, hasHistory = true), asked.overlay)

        viewModel.confirmRemoving()

        val state = awaitState { it.beds.isEmpty() && it.message != null }
        assertEquals(Message(Res.string.message_bed_removed, listOf("Bed 1")), state.message)
    }

    @Test
    fun `cancelling the removal keeps the bed`() = runTest {
        startRemovingBed()

        viewModel.dismiss()

        val state = awaitState { it.overlay == Overlay.None }
        assertEquals(listOf("Bed 1"), state.beds.map { it.name })
    }

    @Test
    fun `a bed with a crop can't be removed`() = runTest {
        plant(0, 0)

        val state = startRemovingBed()

        assertEquals(Overlay.RemoveBlocked(bedId), state.overlay)
        assertEquals(listOf("Bed 1"), state.beds.map { it.name })
    }

    @Test
    fun `a planned crop blocks removal too`() = runTest {
        plant(0, 0, plantedDate = today.plusDays(30))

        val state = startRemovingBed()

        assertEquals(Overlay.RemoveBlocked(bedId), state.overlay)
        assertEquals(BedCounts(planted = 0, planned = 1), state.countsFor(state.beds.single()))
    }

    @Test
    fun `showing the plantings outlines the bed`() = runTest {
        plant(0, 0)
        startRemovingBed()

        viewModel.showPlantings()

        val state = awaitState { it.mode is YardMode.Highlight }
        assertEquals(YardMode.Highlight(bedId), state.mode)
        assertEquals("Bed 1", state.highlightedBed?.name)
    }

    @Test
    fun `clearing the last crop while plantings are shown lets the bed be removed`() = runTest {
        val plantingId = plant(0, 0)
        startRemovingBed()
        viewModel.showPlantings()
        assertEquals(1, awaitState { it.mode is YardMode.Highlight }.cropCount(bedId))

        repo.clearSquare(plantingId, today, notes = null)
        awaitState { it.cropCount(bedId) == 0 }
        viewModel.removeBed()

        assertIs<Overlay.RemoveBed>(awaitState { it.overlay is Overlay.RemoveBed }.overlay)
    }

    @Test
    fun `dismissing the banner leaves the bed alone and returns to the garden`() = runTest {
        plant(0, 0)
        startRemovingBed()
        viewModel.showPlantings()

        viewModel.stopHighlighting()

        val state = awaitState { it.mode == YardMode.Garden }
        assertNull(state.highlightedBed)
        assertEquals(1, state.beds.size)
    }

    @Test
    fun `removing does nothing when no bed is selected`() = runTest {
        awaitState { it.beds.isNotEmpty() }

        viewModel.removeBed()

        assertEquals(Overlay.None, viewModel.uiState.value.overlay)
    }

    @Test
    fun `a full yard says so instead of opening the add sheet`() = runTest {
        repeat(GardenRepository.MAX_BEDS - 1) { repo.addBed("Filler ${it + 1}", 1, 1, BedPlacement(10 + it * 2, 0)) }
        awaitState { it.beds.size == GardenRepository.MAX_BEDS }

        viewModel.startAdding(YardCell(0, 0))

        awaitState { it.overlay == Overlay.YardFull }
    }

    @Test
    fun `removing a bed from a full yard makes room for another`() = runTest {
        repeat(GardenRepository.MAX_BEDS - 1) { repo.addBed("Filler ${it + 1}", 1, 1, BedPlacement(10 + it * 2, 0)) }
        awaitState { it.beds.size == GardenRepository.MAX_BEDS }
        startRemovingBed()
        viewModel.confirmRemoving()
        // The note is the last thing the removal sets, so the dialog is closed by then.
        awaitState { it.beds.size == GardenRepository.MAX_BEDS - 1 && it.message != null }

        viewModel.startAdding(YardCell(0, 0))

        awaitState { it.mode is YardMode.Adding }
    }
}
