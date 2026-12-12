package com.gardeningapp.ui.history

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import java.time.Clock
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HistoryDetailsViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()

    @After
    fun clearViewModels() = viewModels.clear()

    private fun details(repo: GardenRepository, plantingId: Long) =
        HistoryDetailsViewModel(repo, plantingId, Clock.systemUTC()).also { viewModels.put("details", it) }

    @Test
    fun `notes saved elsewhere show up on the details`() = runTest {
        val repo = GardenRepository(db, preferences)
        val bedId = repo.addBed("Back fence", rowCount = 4, columnCount = 4, placement = BedPlacement(0, 0))
        val id = repo.plant(
            bedId,
            0,
            0,
            "Kale",
            variety = null,
            plantedDate = LocalDate.of(2027, 5, 1),
            seedPacketId = null,
        )
        val viewModel = details(repo, id)

        repo.updateNotes(id, "Worms in September")

        val state = viewModel.uiState.first { it.entry?.planting?.notes != null }
        assertEquals("Worms in September", state.entry?.planting?.notes)
        assertEquals("Back fence", state.entry?.bedName)
    }

    @Test
    fun `a planting that doesn't exist loads as gone`() = runTest {
        val viewModel = details(GardenRepository(db, preferences), plantingId = 99)

        assertNull(viewModel.uiState.first { it.isLoaded }.entry)
    }
}
