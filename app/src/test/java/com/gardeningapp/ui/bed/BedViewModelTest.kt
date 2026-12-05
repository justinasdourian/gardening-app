package com.gardeningapp.ui.bed

import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class BedViewModelTest : DatabaseTestBase() {
    private val today = LocalDate.of(2026, 12, 5)
    private val clock = Clock.fixed(today.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)

    private lateinit var repo: GardenRepository
    private lateinit var viewModel: BedViewModel

    @Before
    fun createViewModel() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repo = GardenRepository(db)
        viewModel = BedViewModel(repo, clock)
    }

    @After
    fun resetDispatcher() {
        Dispatchers.resetMain()
    }

    private suspend fun awaitState(predicate: (BedUiState) -> Boolean): BedUiState = viewModel.uiState.first(predicate)

    private suspend fun awaitBed(): Bed = requireNotNull(awaitState { it.bed != null }.bed)

    private suspend fun awaitForm(predicate: (PlantingForm) -> Boolean = { true }): PlantingForm {
        val state = awaitState { state -> state.formOrNull()?.let(predicate) == true }
        return requireNotNull(state.formOrNull())
    }

    private fun BedUiState.formOrNull(): PlantingForm? = (overlay as? Overlay.Form)?.form

    private suspend fun plant(row: Int, column: Int, crop: String, plantedDate: LocalDate = today.minusDays(10)) {
        repo.plant(awaitBed().id, row, column, crop, variety = null, plantCount = 1, plantedDate = plantedDate)
        awaitState { Square(row, column) in it.plantings }
    }

    @Test
    fun `tapping an empty square opens an empty form dated today`() = runTest {
        awaitBed()

        viewModel.selectSquare(Square(1, 2))

        val form = awaitForm()
        assertEquals(Square(1, 2), form.square)
        assertNull(form.editingPlantingId)
        assertEquals(today, form.plantedDate)
        assertEquals(1, form.plantCount)
        assertFalse(form.canSave)
    }

    @Test
    fun `saving the form plants the square and closes the sheet`() = runTest {
        awaitBed()
        viewModel.selectSquare(Square(0, 0))
        viewModel.updateCropName("Garlic")
        viewModel.updateVariety("Music")
        viewModel.updatePlantCount(9)

        viewModel.save()

        val state = awaitState { it.overlay == Overlay.None && Square(0, 0) in it.plantings }
        val planting = state.plantings.getValue(Square(0, 0))
        assertEquals("Garlic", planting.cropName)
        assertEquals("Music", planting.variety)
        assertEquals(9, planting.plantCount)
        assertEquals(today, planting.plantedDate)
    }

    @Test
    fun `tapping a planted square shows its details`() = runTest {
        plant(2, 1, "Kale")

        viewModel.selectSquare(Square(2, 1))

        assertEquals(Overlay.Details(Square(2, 1)), awaitState { it.overlay !is Overlay.None }.overlay)
    }

    @Test
    fun `editing a planting saves the change and returns to its details`() = runTest {
        plant(2, 1, "Kale")
        viewModel.selectSquare(Square(2, 1))
        viewModel.startEditing()
        assertEquals("Kale", awaitForm().cropName)

        viewModel.updateVariety("Lacinato")
        viewModel.save()

        val state = awaitState { it.plantings[Square(2, 1)]?.variety == "Lacinato" }
        assertEquals(Overlay.Details(Square(2, 1)), awaitState { it.overlay is Overlay.Details }.overlay)
        assertEquals(1, state.plantings.size)
    }

    @Test
    fun `clearing a square keeps its history with the chosen removal date`() = runTest {
        plant(3, 3, "Lettuce", plantedDate = today.minusDays(50))
        viewModel.selectSquare(Square(3, 3))
        viewModel.startClearing()
        val clear = assertIs<Overlay.Clear>(awaitState { it.overlay is Overlay.Clear }.overlay)
        assertEquals(today, clear.removedDate)

        viewModel.updateRemovedDate(today.minusDays(2))
        viewModel.confirmClear()

        awaitState { it.plantings.isEmpty() && it.overlay == Overlay.None }
        val history = repo.getSquareHistory(awaitBed().id, 3, 3)
        assertEquals(today.minusDays(2), history.single().removedDate)
    }

    @Test
    fun `clearing a planned planting starts at its planned date`() = runTest {
        val planned = today.plusDays(70)
        plant(7, 0, "Peas", plantedDate = planned)
        viewModel.selectSquare(Square(7, 0))

        viewModel.startClearing()

        val clear = assertIs<Overlay.Clear>(awaitState { it.overlay is Overlay.Clear }.overlay)
        assertEquals(planned, clear.removedDate)
    }

    @Test
    fun `the form suggests crops and varieties used before`() = runTest {
        val bedId = awaitBed().id
        repo.plant(bedId, 0, 0, "Tomato", "Sungold", 1, today)
        repo.plant(bedId, 0, 1, "Tomato", "Cherokee Purple", 1, today)
        repo.plant(bedId, 0, 2, "Turnip", null, 1, today)
        viewModel.selectSquare(Square(5, 3))

        viewModel.updateCropName("to")
        // Waits for exactly the expected chips, since the empty field first suggests every crop.
        awaitForm { it.cropName == "to" && it.cropSuggestions == listOf("Tomato") }

        viewModel.updateCropName("Tomato")
        val form = awaitForm { it.varietySuggestions.isNotEmpty() }
        assertEquals(emptyList(), form.cropSuggestions)
        assertEquals(listOf("Cherokee Purple", "Sungold"), form.varietySuggestions)
    }

    @Test
    fun `planting a square that filled up meanwhile shows an error`() = runTest {
        val bedId = awaitBed().id
        viewModel.selectSquare(Square(4, 0))
        repo.plant(bedId, 4, 0, "Carrot", null, 1, today)
        viewModel.updateCropName("Onion")

        viewModel.save()

        val form = awaitForm { it.errorRes != null }
        assertEquals(R.string.error_square_occupied, form.errorRes)
        assertTrue(form.canSave)
    }
}
