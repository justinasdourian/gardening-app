package com.gardeningapp.ui.notes

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plantFoot
import com.gardeningapp.data.plusDays
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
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
class NotesEditorViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()

    private val today = LocalDate(2026, 12, 5)

    private lateinit var repo: GardenRepository
    private var plantingId = 0L

    @Before
    fun createRepository() = runTest {
        repo = GardenRepository(db, preferences)
        val bedId = repo.addBed("Back fence", 4, 4, BedPlacement(0, 0))
        plantingId =
            repo.plantFoot(
                bedId,
                0,
                0,
                "Tomato",
                "Sungold",
                plantedDate = today.minusDays(10),
                notes = "Sweet",
                seedPacketId = null,
            )
    }

    @After
    fun clearViewModels() = viewModels.clear()

    private fun editor(id: Long) = NotesEditorViewModel(repo, id).also { viewModels.put("notes", it) }

    private suspend fun NotesEditorViewModel.loaded(): NotesEditorUiState = uiState.first { it.isLoaded }

    @Test
    fun `the editor starts with the planting's notes and its names`() = runTest {
        val state = editor(plantingId).loaded()

        assertEquals("Sweet", state.draft)
        assertEquals("Tomato", state.cropName)
        assertEquals("Sungold", state.variety)
        assertEquals("Back fence", state.bedName)
        assertFalse(state.isDirty)
    }

    private suspend fun awaitNotes(expected: String?) {
        repo.observeHistoryEntry(plantingId).first { it?.planting?.notes == expected }
    }

    @Test
    fun `a draft saved as the screen closes for good is still written`() = runTest {
        val viewModel = editor(plantingId)
        viewModel.loaded()
        viewModel.updateDraft("Sweet and early")

        viewModel.saveDraft()
        viewModels.clear()

        awaitNotes("Sweet and early")
    }

    @Test
    fun `closing with edits saves them`() = runTest {
        val viewModel = editor(plantingId)
        viewModel.loaded()
        viewModel.updateDraft("Something new")

        viewModel.close()

        viewModel.uiState.first { it.isFinished }
        assertEquals("Something new", repo.getPlanting(plantingId)?.notes)
    }

    @Test
    fun `leaving without closing saves the draft and keeps the editor open`() = runTest {
        val viewModel = editor(plantingId)
        viewModel.loaded()
        viewModel.updateDraft("Aphids in June")

        viewModel.saveDraft()

        awaitNotes("Aphids in June")
        assertFalse(viewModel.uiState.first { !it.isDirty }.isFinished)
    }

    @Test
    fun `erasing the notes and closing removes them`() = runTest {
        val viewModel = editor(plantingId)
        viewModel.loaded()
        viewModel.updateDraft("")

        viewModel.close()

        viewModel.uiState.first { it.isFinished }
        assertNull(repo.getPlanting(plantingId)?.notes)
    }

    @Test
    fun `the draft is cut at the limit and an emoji counts as one character`() = runTest {
        val viewModel = editor(plantingId)
        viewModel.loaded()
        val emoji = "🍅"

        viewModel.updateDraft(emoji.repeat(5_001))

        val state = viewModel.uiState.value
        assertEquals(5_000, state.characterCount)
        assertTrue(state.isCounterShown)
    }

    @Test
    fun `the counter only shows near the limit`() = runTest {
        val viewModel = editor(plantingId)
        viewModel.loaded()

        viewModel.updateDraft("a".repeat(4_500))
        assertFalse(viewModel.uiState.value.isCounterShown)

        viewModel.updateDraft("a".repeat(4_501))
        assertTrue(viewModel.uiState.value.isCounterShown)
    }

    @Test
    fun `an editor for a canceled plan closes itself`() = runTest {
        val bedId = repo.observeYard().first().single().id
        val planned = repo.plantFoot(
            bedId,
            1,
            0,
            "Peas",
            plantedDate = today.plusDays(5),
            seedPacketId = null,
            today = today,
        )
        repo.cancelPlan(planned)

        val viewModel = editor(planned)

        assertTrue(viewModel.uiState.first { it.isFinished }.isFinished)
    }

    @Test
    fun `a planned planting without notes opens an empty editor and saving it keeps notes null`() = runTest {
        val bedId = repo.observeYard().first().single().id
        val planned = repo.plantFoot(
            bedId,
            1,
            0,
            "Peas",
            plantedDate = today.plusDays(5),
            seedPacketId = null,
            today = today,
        )
        val viewModel = editor(planned)

        val state = viewModel.loaded()
        viewModel.close()

        assertEquals("", state.draft)
        assertFalse(state.isDirty)
        assertTrue(viewModel.uiState.first { it.isFinished }.isFinished)
        assertNull(repo.getPlanting(planned)?.notes)
    }
}
