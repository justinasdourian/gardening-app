package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SeedsViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val clock = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC)

    private lateinit var seeds: SeedRepository
    private lateinit var viewModel: SeedsViewModel

    @Before
    fun createViewModel() {
        seeds = SeedRepository(db, GardenRepository(db, preferences).crops, clock)
        viewModel = SeedsViewModel(seeds)
        viewModels.put("seeds", viewModel)
    }

    @After
    fun clearViewModels() = viewModels.clear()

    private suspend fun addPacket(crop: String, variety: String? = null, amount: SeedAmount = SeedAmount.Full) =
        seeds.addPacket(PacketDraft(crop, variety, 2025, amount, null, null, null))

    private suspend fun awaitState(predicate: (SeedsUiState) -> Boolean) = viewModel.uiState.first(predicate)

    @Test
    fun `with no packets the state is loaded and empty`() = runTest {
        val state = awaitState { it.isLoaded }

        assertFalse(state.hasPackets)
        assertTrue(state.list.crops.isEmpty())
    }

    @Test
    fun `a saved packet appears under its crop`() = runTest {
        addPacket("Tomato", "Sungold")

        val state = awaitState { it.hasPackets }

        assertEquals(listOf("Tomato"), state.list.crops.map { it.name })
    }

    @Test
    fun `searching narrows the list and shows used-up packets`() = runTest {
        addPacket("Tomato", "Sungold")
        addPacket("Lettuce", "Little Gem", SeedAmount.Empty)

        viewModel.updateQuery("gem")
        // Wait for the match itself: the query can land before the second packet reaches this view model.
        val state = awaitState { it.query == "gem" && it.list.crops.isNotEmpty() }

        assertEquals(listOf("Lettuce"), state.list.crops.map { it.name })
        assertTrue(state.hasPackets)
    }

    @Test
    fun `a search with no match keeps the tab out of its first-run state`() = runTest {
        addPacket("Tomato")
        awaitState { it.hasPackets }

        viewModel.updateQuery("okra")
        val state = awaitState { it.query == "okra" }

        assertTrue(state.hasPackets)
        assertTrue(state.list.crops.isEmpty())
    }
}
