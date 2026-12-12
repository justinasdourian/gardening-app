package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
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
class PacketFormViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val clock = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC)

    private lateinit var seeds: SeedRepository
    private lateinit var viewModel: PacketFormViewModel
    private var saved: SavedPacket? = null

    @Before
    fun createViewModel() {
        seeds = SeedRepository(db, GardenRepository(db, preferences).crops, clock)
        viewModel = PacketFormViewModel(seeds, clock)
        viewModels.put("form", viewModel)
    }

    @After
    fun clearViewModels() = viewModels.clear()

    private suspend fun awaitSaved() = seeds.observePackets().first { it.isNotEmpty() }

    @Test
    fun `save needs a crop`() {
        assertFalse(viewModel.uiState.value.canSave)

        viewModel.updateCrop("  ")
        assertFalse(viewModel.uiState.value.canSave)

        viewModel.updateCrop("tomato")
        assertTrue(viewModel.uiState.value.canSave)
    }

    @Test
    fun `a prefilled crop doesn't replace what was typed`() {
        viewModel.prefillCrop("okra")
        viewModel.prefillCrop("beet")

        assertEquals("okra", viewModel.uiState.value.cropName)
    }

    @Test
    fun `saving a full form stores the packet and reports it`() = runTest {
        viewModel.updateCrop("tomato")
        viewModel.updateVariety(" Sungold ")
        viewModel.updateYear("2025")
        viewModel.updateCount("30")
        viewModel.updateAmount(SeedAmount.Some)
        viewModel.updateSource("Baker Creek")
        viewModel.updateNotes("Slow in cold soil")

        viewModel.save { saved = it }
        val packet = awaitSaved().single()

        assertEquals("Tomato", packet.cropName)
        assertEquals("Sungold", packet.variety)
        assertEquals(2025, packet.year)
        assertEquals(30, packet.seedCount)
        assertEquals(SeedAmount.Some, packet.amount)
        assertEquals("Baker Creek", packet.source)
        assertEquals("Slow in cold soil", packet.notes)
        assertEquals(SavedPacket("Sungold", 2025), saved)
    }

    @Test
    fun `a crop only is a valid packet, named by its crop`() = runTest {
        viewModel.updateCrop("basil")

        viewModel.save { saved = it }
        val packet = awaitSaved().single()

        assertNull(packet.year)
        assertEquals(SeedAmount.Full, packet.amount)
        assertEquals(SavedPacket("Basil", null), saved)
    }

    @Test
    fun `a crop that exists in another case keeps its spelling`() = runTest {
        seeds.addPacket(com.gardeningapp.data.PacketDraft("TomaTo", null, null, SeedAmount.Full, null, null, null))
        viewModel.updateCrop("tomato")

        viewModel.save {}
        val packets = seeds.observePackets().first { it.size == 2 }

        assertEquals(listOf("TomaTo", "TomaTo"), packets.map { it.cropName })
    }

    @Test
    fun `a year outside the range or a bad count is flagged and nothing is saved`() = runTest {
        viewModel.updateCrop("tomato")
        viewModel.updateYear("1899")
        viewModel.updateCount("0")

        viewModel.save { saved = it }

        val state = viewModel.uiState.value
        assertTrue(state.isYearInvalid)
        assertTrue(state.isCountInvalid)
        assertTrue(seeds.observePackets().first().isEmpty())
        assertNull(saved)
    }

    @Test
    fun `typing again clears the flag, and year and count keep only digits`() {
        viewModel.updateCrop("tomato")
        viewModel.updateYear("1899")
        viewModel.save {}

        viewModel.updateYear("20a25x9")

        assertEquals("2025", viewModel.uiState.value.yearText)
        assertFalse(viewModel.uiState.value.isYearInvalid)
    }
}
