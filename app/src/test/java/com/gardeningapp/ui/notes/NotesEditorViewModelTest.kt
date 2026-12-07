package com.gardeningapp.ui.notes

import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
class NotesEditorViewModelTest : DatabaseTestBase() {
    private val today = LocalDate.of(2026, 12, 5)

    private lateinit var repo: GardenRepository
    private var plantingId = 0L

    @Before
    fun createRepository() = runTest {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repo = GardenRepository(db)
        val bedId = repo.addBed("Back fence", 4, 4, BedPlacement(0, 0))
        plantingId = repo.plant(bedId, 0, 0, "Tomato", "Sungold", plantedDate = today.minusDays(10), notes = "Sweet")
    }

    @After
    fun resetDispatcher() {
        Dispatchers.resetMain()
    }

    private suspend fun NotesEditorViewModel.loaded(): NotesEditorUiState = uiState.first { it.isLoaded }

    @Test
    fun `the editor starts with the planting's notes and its names`() = runTest {
        val state = NotesEditorViewModel(repo, plantingId).loaded()

        assertEquals("Sweet", state.draft)
        assertEquals("Tomato", state.cropName)
        assertEquals("Sungold", state.variety)
        assertEquals("Back fence", state.bedName)
        assertFalse(state.isDirty)
    }

    @Test
    fun `saving writes the notes and finishes`() = runTest {
        val viewModel = NotesEditorViewModel(repo, plantingId)
        viewModel.loaded()

        viewModel.updateDraft("Sweet and early")
        viewModel.save()

        assertTrue(viewModel.uiState.first { it.isFinished }.isFinished)
        assertEquals("Sweet and early", repo.getPlanting(plantingId)?.notes)
    }

    @Test
    fun `closing an unchanged editor finishes without asking`() = runTest {
        val viewModel = NotesEditorViewModel(repo, plantingId)
        viewModel.loaded()

        viewModel.requestClose()

        val state = viewModel.uiState.value
        assertTrue(state.isFinished)
        assertFalse(state.isDiscardAsked)
    }

    @Test
    fun `closing with edits asks first and discarding keeps the old notes`() = runTest {
        val viewModel = NotesEditorViewModel(repo, plantingId)
        viewModel.loaded()
        viewModel.updateDraft("Something new")

        viewModel.requestClose()

        assertTrue(viewModel.uiState.value.isDiscardAsked)
        assertFalse(viewModel.uiState.value.isFinished)

        viewModel.keepEditing()
        assertFalse(viewModel.uiState.value.isDiscardAsked)

        viewModel.requestClose()
        viewModel.discard()

        assertTrue(viewModel.uiState.value.isFinished)
        assertEquals("Sweet", repo.getPlanting(plantingId)?.notes)
    }

    @Test
    fun `the draft is cut at the limit and an emoji counts as one character`() = runTest {
        val viewModel = NotesEditorViewModel(repo, plantingId)
        viewModel.loaded()
        val emoji = "🍅"

        viewModel.updateDraft(emoji.repeat(5_001))

        val state = viewModel.uiState.value
        assertEquals(5_000, state.characterCount)
        assertTrue(state.isCounterShown)
    }

    @Test
    fun `the counter only shows near the limit`() = runTest {
        val viewModel = NotesEditorViewModel(repo, plantingId)
        viewModel.loaded()

        viewModel.updateDraft("a".repeat(4_500))
        assertFalse(viewModel.uiState.value.isCounterShown)

        viewModel.updateDraft("a".repeat(4_501))
        assertTrue(viewModel.uiState.value.isCounterShown)
    }

    @Test
    fun `an editor for a canceled plan closes itself`() = runTest {
        val bedId = repo.observeYard().first().single().id
        val planned = repo.plant(bedId, 1, 0, "Peas", plantedDate = today.plusDays(5))
        repo.cancelPlan(planned, today)

        val viewModel = NotesEditorViewModel(repo, planned)

        assertTrue(viewModel.uiState.first { it.isFinished }.isFinished)
    }

    @Test
    fun `a planned planting without notes opens an empty editor and saving it keeps notes null`() = runTest {
        val bedId = repo.observeYard().first().single().id
        val planned = repo.plant(bedId, 1, 0, "Peas", plantedDate = today.plusDays(5))
        val viewModel = NotesEditorViewModel(repo, planned)

        val state = viewModel.loaded()
        viewModel.save()

        assertEquals("", state.draft)
        assertFalse(state.isDirty)
        assertTrue(viewModel.uiState.first { it.isFinished }.isFinished)
        assertNull(repo.getPlanting(planned)?.notes)
    }
}
