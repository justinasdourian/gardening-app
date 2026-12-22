package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.plantFoot
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PacketFormEditViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val clock = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC)
    private val today = LocalDate.of(2026, 6, 1)

    private lateinit var garden: GardenRepository
    private lateinit var seeds: SeedRepository
    private var bedId = 0L

    @Before
    fun createRepositories() = runTest {
        garden = GardenRepository(db, preferences)
        seeds = SeedRepository(db, garden.crops, clock)
        bedId = garden.addBed("Herbs", 4, 4, BedPlacement(0, 0))
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private suspend fun addPacket(crop: String = "Tomato", variety: String? = "Sungold", year: Int? = 2025): Long =
        seeds.addPacket(PacketDraft(crop, variety, year, SeedAmount.Some, 30, "Baker Creek", "Slow"))

    private suspend fun editing(id: Long): PacketFormViewModel {
        val viewModel = PacketFormViewModel(seeds, garden.crops, clock, id)
        viewModels.put("edit-$id", viewModel)
        viewModel.uiState.first { it.cropName.isNotEmpty() }
        return viewModel
    }

    private suspend fun varietyOf(id: Long) = seeds.observePackets().first().single { it.id == id }.variety

    @Test
    fun `editing starts with the packet's details and asks nothing on close`() = runTest {
        val viewModel = editing(addPacket())

        val state = viewModel.uiState.value
        assertTrue(state.isEditing)
        assertEquals("Tomato", state.cropName)
        assertEquals("Sungold", state.variety)
        assertEquals("2025", state.yearText)
        assertEquals("30", state.countText)
        assertEquals(SeedAmount.Some, state.amount)
        assertEquals("Baker Creek", state.source)
        assertEquals("Slow", state.notes)
        assertFalse(state.isCropLocked)
        assertFalse(viewModel.hasUnsavedInput)
    }

    @Test
    fun `a saved edit changes the packet and reports it as an edit`() = runTest {
        val id = addPacket()
        val viewModel = editing(id)
        val saved = CompletableDeferred<SavedPacket>()

        viewModel.updateYear("2024")
        viewModel.save { saved.complete(it) }

        assertEquals(SavedPacket("Sungold", 2024, isEdit = true), saved.await())
        assertEquals(2024, seeds.observePackets().first().single().year)
    }

    @Test
    fun `a crop is locked once something is planted from the packet`() = runTest {
        val id = addPacket()
        garden.plantFoot(bedId, 0, 0, "Tomato", plantedDate = today, seedPacketId = id)

        assertTrue(editing(id).uiState.value.isCropLocked)
    }

    @Test
    fun `a crop change on a packet only a planned planting uses is refused and reverted`() = runTest {
        val id = addPacket()
        garden.plantFoot(bedId, 0, 0, "Tomato", plantedDate = today.plusDays(7), seedPacketId = id, today = today)
        val viewModel = editing(id)
        assertFalse(viewModel.uiState.value.isCropLocked)

        viewModel.updateCrop("Pepper")
        viewModel.save {}
        viewModel.uiState.first { it.isCropLocked }

        assertEquals("Tomato", viewModel.uiState.value.cropName)
        assertEquals("Tomato", seeds.observePackets().first().single().cropName)
    }

    @Test
    fun `fixing only the case of a variety renames it everywhere without asking`() = runTest {
        val id = addPacket(variety = "sungold")
        val other = addPacket(variety = "sungold", year = 2024)
        garden.plantFoot(bedId, 0, 0, "Tomato", variety = "sungold", plantedDate = today, seedPacketId = null)
        val viewModel = editing(id)
        val saved = CompletableDeferred<SavedPacket>()

        viewModel.updateVariety("Sungold")
        viewModel.save { saved.complete(it) }
        saved.await()

        assertNull(viewModel.uiState.value.scopePrompt)
        assertEquals("Sungold", varietyOf(id))
        assertEquals("Sungold", varietyOf(other))
        assertEquals("Sungold", garden.observeHistory().first().single().planting.variety)
        assertFalse(saved.await().isRenamedEverywhere)
    }

    @Test
    fun `a new variety name used elsewhere asks whether to rename everywhere`() = runTest {
        val id = addPacket()
        addPacket(year = 2024)
        garden.plantFoot(bedId, 0, 0, "Tomato", variety = "Sungold", plantedDate = today, seedPacketId = null)
        val viewModel = editing(id)

        viewModel.updateVariety("Sun Gold")
        viewModel.save { error("Nothing should be saved before the answer") }
        viewModel.uiState.first { it.scopePrompt != null }

        val prompt = VarietyScopePrompt("Sungold", "Sun Gold", otherPackets = 1, plantings = 1)
        assertEquals(prompt, viewModel.uiState.value.scopePrompt)
        assertEquals("Sungold", varietyOf(id))
    }

    @Test
    fun `choosing everywhere renames the variety on every packet and planting`() = runTest {
        val id = addPacket()
        val other = addPacket(year = 2024)
        garden.plantFoot(bedId, 0, 0, "Tomato", variety = "Sungold", plantedDate = today, seedPacketId = null)
        val viewModel = editing(id)
        val saved = CompletableDeferred<SavedPacket>()
        viewModel.updateVariety("Sun Gold")
        viewModel.save {}
        viewModel.uiState.first { it.scopePrompt != null }

        viewModel.chooseScope(isEverywhere = true) { saved.complete(it) }

        assertEquals(SavedPacket("Sun Gold", 2025, isEdit = true, isRenamedEverywhere = true), saved.await())
        assertEquals("Sun Gold", varietyOf(id))
        assertEquals("Sun Gold", varietyOf(other))
        assertEquals("Sun Gold", garden.observeHistory().first().single().planting.variety)
        assertNull(viewModel.uiState.value.scopePrompt)
    }

    @Test
    fun `choosing just this packet leaves the others`() = runTest {
        val id = addPacket()
        val other = addPacket(year = 2024)
        val viewModel = editing(id)
        val saved = CompletableDeferred<SavedPacket>()
        viewModel.updateVariety("Sun Gold")
        viewModel.save {}
        viewModel.uiState.first { it.scopePrompt != null }

        viewModel.chooseScope(isEverywhere = false) { saved.complete(it) }

        assertFalse(saved.await().isRenamedEverywhere)
        assertEquals("Sun Gold", varietyOf(id))
        assertEquals("Sungold", varietyOf(other))
    }

    @Test
    fun `dismissing the question saves nothing and keeps the form`() = runTest {
        val id = addPacket()
        addPacket(year = 2024)
        val viewModel = editing(id)
        viewModel.updateVariety("Sun Gold")
        viewModel.save {}
        viewModel.uiState.first { it.scopePrompt != null }

        viewModel.dismissScope()

        assertNull(viewModel.uiState.value.scopePrompt)
        assertEquals("Sun Gold", viewModel.uiState.value.variety)
        assertEquals("Sungold", varietyOf(id))
    }

    @Test
    fun `a variety nothing else uses changes without asking`() = runTest {
        val id = addPacket()
        val viewModel = editing(id)
        val saved = CompletableDeferred<SavedPacket>()

        viewModel.updateVariety("Sun Gold")
        viewModel.save { saved.complete(it) }
        saved.await()

        assertNull(viewModel.uiState.value.scopePrompt)
        assertEquals("Sun Gold", varietyOf(id))
    }

    @Test
    fun `renaming onto a variety the crop already has just moves this packet`() = runTest {
        val id = addPacket()
        addPacket(year = 2024)
        val target = addPacket(variety = "Black Cherry", year = 2023)
        val viewModel = editing(id)
        val saved = CompletableDeferred<SavedPacket>()

        viewModel.updateVariety("black cherry")
        viewModel.save { saved.complete(it) }
        saved.await()

        assertNull(viewModel.uiState.value.scopePrompt)
        assertEquals("Black Cherry", varietyOf(id))
        assertEquals("Black Cherry", varietyOf(target))
        assertEquals("Sungold", seeds.observePackets().first().single { it.year == 2024 }.variety)
    }
}
