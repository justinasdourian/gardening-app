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
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.message_add_bed_tip
import com.gardeningapp.testTiming
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class YardAddBedTipTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val clock = { LocalDate(2026, 12, 5) }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private fun openYard(repo: GardenRepository): YardViewModel {
        val viewModel =
            YardViewModel(
                repo,
                SeedRepository(db, repo.crops, clock),
                ReminderRepository(db),
                clock,
                AnimationSettings(preferences),
                testTiming(db),
            )
        viewModels.put("yard-${viewModels.keys().size}", viewModel)
        return viewModel
    }

    private suspend fun GardenRepository.addFirstBed() =
        addBed("Bed 1", rowCount = 4, columnCount = 4, placement = BedPlacement(0, 0))

    @Test
    fun `an upgrader with a bed sees the tip once`() = runTest {
        val repo = GardenRepository(db, preferences)
        repo.addFirstBed()

        val state = openYard(repo).uiState.first { it.message != null }

        assertEquals(Res.string.message_add_bed_tip, state.message?.textRes)
        assertTrue(repo.hasSeenAddBedTip.first())
    }

    @Test
    fun `the tip doesn't come back once seen`() = runTest {
        val repo = GardenRepository(db, preferences)
        repo.addFirstBed()
        repo.markAddBedTipSeen()
        val viewModel = openYard(repo)

        val state = viewModel.uiState.first { it.isLoaded && it.beds.isNotEmpty() }

        assertEquals(null, state.message)
        assertTrue(repo.hasSeenAddBedTip.first())
    }

    @Test
    fun `an empty yard shows no tip, and the first bed brings it`() = runTest {
        val repo = GardenRepository(db, preferences)
        val viewModel = openYard(repo)
        viewModel.uiState.first { it.isLoaded }

        assertFalse(repo.hasSeenAddBedTip.first())
        viewModel.startAdding(YardCell(0, 0))
        viewModel.uiState.first { it.adding?.name?.isNotEmpty() == true }
        viewModel.confirmAdding()
        viewModel.uiState.first { it.mode is YardMode.Editing }
        viewModel.dismissMessage()
        viewModel.finishEditing()

        val state = viewModel.uiState.first { it.message?.textRes == Res.string.message_add_bed_tip }
        assertEquals(YardMode.Garden, state.mode)
    }
}
