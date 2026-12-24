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
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class YardWelcomeTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val clock = Clock.fixed(LocalDate.of(2026, 12, 5).atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private fun openYard(): YardViewModel {
        val viewModel = GardenRepository(db, preferences).let {
            YardViewModel(
                it,
                SeedRepository(db, it.crops, clock),
                ReminderRepository(db),
                clock,
                AnimationSettings(preferences),
            )
        }
        viewModels.put("yard-${viewModels.keys().size}", viewModel)
        return viewModel
    }

    private suspend fun YardViewModel.awaitLoaded(): YardUiState = uiState.first { it.isLoaded }

    private suspend fun addBed(repo: GardenRepository) =
        repo.addBed("Bed 1", rowCount = 4, columnCount = 4, placement = BedPlacement(0, 0))

    @Test
    fun `a new install with an empty yard is welcomed, and the flag is set`() = runTest {
        val state = openYard().awaitLoaded()

        assertTrue(state.isWelcoming)
        assertTrue(GardenRepository(db, preferences).hasSeenWelcome.first())
    }

    @Test
    fun `an empty yard after the welcome is the normal empty yard`() = runTest {
        GardenRepository(db, preferences).markWelcomeSeen()

        val state = openYard().awaitLoaded()

        assertFalse(state.isWelcoming)
        assertTrue(state.beds.isEmpty())
    }

    @Test
    fun `an upgrader with beds isn't welcomed, and the flag is set`() = runTest {
        val repo = GardenRepository(db, preferences)
        addBed(repo)

        val state = openYard().awaitLoaded()

        assertFalse(state.isWelcoming)
        assertTrue(repo.hasSeenWelcome.first())
    }

    @Test
    fun `an upgrader who removes every bed still never sees the welcome`() = runTest {
        val repo = GardenRepository(db, preferences)
        val bedId = addBed(repo)
        val viewModel = openYard()
        viewModel.awaitLoaded()

        repo.removeBed(bedId, LocalDate.of(2026, 12, 5))
        val state = viewModel.uiState.first { it.beds.isEmpty() }

        assertFalse(state.isWelcoming)
    }

    @Test
    fun `canceling the new bed outline keeps the welcome`() = runTest {
        val viewModel = openYard()
        viewModel.awaitLoaded()

        viewModel.startAdding(YardCell(0, 0))
        viewModel.uiState.first { it.mode is YardMode.Adding }
        viewModel.cancelAdding()

        assertTrue(viewModel.uiState.first { it.mode == YardMode.Garden }.isWelcoming)
    }

    @Test
    fun `adding the first bed ends the welcome, and removing it later doesn't bring it back`() = runTest {
        val repo = GardenRepository(db, preferences)
        val viewModel = openYard()
        viewModel.awaitLoaded()

        val bedId = addBed(repo)
        val withBed = viewModel.uiState.first { it.beds.isNotEmpty() && !it.isWelcoming }
        repo.removeBed(bedId, LocalDate.of(2026, 12, 5))
        val emptyAgain = viewModel.uiState.first { it.beds.isEmpty() }

        assertEquals(1, withBed.beds.size)
        assertFalse(emptyAgain.isWelcoming)
    }

    @Test
    fun `a view model that restarts mid-welcome shows the normal empty yard`() = runTest {
        openYard().awaitLoaded()

        val state = openYard().awaitLoaded()

        assertFalse(state.isWelcoming)
    }
}
