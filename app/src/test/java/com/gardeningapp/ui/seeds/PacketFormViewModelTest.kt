package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.DayRange
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.GrowingInfo
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import java.time.Clock
import java.time.Instant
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
class PacketFormViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val clock = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC)

    private lateinit var seeds: SeedRepository
    private lateinit var viewModel: PacketFormViewModel
    private val saved = CompletableDeferred<SavedPacket>()

    @Before
    fun createViewModel() {
        val crops = GardenRepository(db, preferences).crops
        seeds = SeedRepository(db, crops, clock)
        viewModel = PacketFormViewModel(seeds, crops, clock)
        viewModels.put("form", viewModel)
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private suspend fun awaitSaved() = seeds.observePackets().first { it.isNotEmpty() }

    @Test
    fun `typed growing info is saved with the packet`() = runTest {
        viewModel.updateCrop("tomato")
        viewModel.updateGrowing(GrowingField.DaysToMaturity, "60-90")
        viewModel.updateGrowing(GrowingField.DaysToEmerge, "7")
        viewModel.updateGrowing(GrowingField.PlantingDepth, "¼ in")
        viewModel.updateGrowing(GrowingField.Spacing, "24 in")

        viewModel.save(saved::complete)

        val growing = awaitSaved().single().growing
        assertEquals(GrowingInfo(DayRange(60, 90), DayRange(7), "¼ in", "24 in"), growing)
    }

    @Test
    fun `a day field that isn't a number or a range is flagged and nothing is saved`() = runTest {
        viewModel.updateCrop("tomato")
        viewModel.updateGrowing(GrowingField.DaysToMaturity, "90-60")
        viewModel.updateGrowing(GrowingField.DaysToEmerge, "0")

        viewModel.save(saved::complete)

        assertTrue(viewModel.uiState.value.isMaturityInvalid)
        assertTrue(viewModel.uiState.value.isEmergeInvalid)
        assertTrue(seeds.observePackets().first().isEmpty())

        viewModel.updateGrowing(GrowingField.DaysToMaturity, "60")
        assertFalse(viewModel.uiState.value.isMaturityInvalid)
        assertTrue(viewModel.uiState.value.isEmergeInvalid)
    }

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

        viewModel.save { saved.complete(it) }
        val packet = awaitSaved().single()

        assertEquals("Tomato", packet.cropName)
        assertEquals("Sungold", packet.variety)
        assertEquals(2025, packet.year)
        assertEquals(30, packet.seedCount)
        assertEquals(SeedAmount.Some, packet.amount)
        assertEquals("Baker Creek", packet.source)
        assertEquals("Slow in cold soil", packet.notes)
        assertEquals(SavedPacket("Sungold", 2025), saved.await().copy(id = null))
    }

    @Test
    fun `a crop only is a valid packet, named by its crop`() = runTest {
        viewModel.updateCrop("basil")

        viewModel.save { saved.complete(it) }
        val packet = awaitSaved().single()

        assertNull(packet.year)
        assertEquals(SeedAmount.Full, packet.amount)
        assertEquals(SavedPacket("Basil", null), saved.await().copy(id = null))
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

        viewModel.save { saved.complete(it) }

        val state = viewModel.uiState.value
        assertTrue(state.isYearInvalid)
        assertTrue(state.isCountInvalid)
        assertTrue(seeds.observePackets().first().isEmpty())
        assertFalse(saved.isCompleted)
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

    @Test
    fun `save and add another keeps the year and source and clears the rest`() = runTest {
        viewModel.updateCrop("tomato")
        viewModel.updateVariety("Sungold")
        viewModel.updateYear("2025")
        viewModel.updateCount("30")
        viewModel.updateAmount(SeedAmount.Low)
        viewModel.updateSource("Baker Creek")
        viewModel.updateNotes("Slow")

        viewModel.saveAndAddAnother { saved.complete(it) }
        awaitSaved()
        val form = viewModel.uiState.first { !it.isSaving && it.cropName.isEmpty() }

        assertEquals(SavedPacket("Sungold", 2025, isAddingAnother = true), saved.await().copy(id = null))
        assertEquals("2025", form.yearText)
        assertEquals("Baker Creek", form.source)
        assertEquals("", form.variety)
        assertEquals("", form.countText)
        assertEquals("", form.notes)
        assertEquals(SeedAmount.Full, form.amount)
        assertFalse(viewModel.hasUnsavedInput)
    }

    @Test
    fun `closing asks only when something was typed or changed`() {
        assertFalse(viewModel.hasUnsavedInput)

        viewModel.prefillCrop("okra")
        assertFalse(viewModel.hasUnsavedInput)

        viewModel.updateAmount(SeedAmount.Low)
        assertTrue(viewModel.hasUnsavedInput)

        viewModel.updateAmount(SeedAmount.Full)
        assertFalse(viewModel.hasUnsavedInput)

        viewModel.updateNotes("x")
        assertTrue(viewModel.hasUnsavedInput)
    }

    @Test
    fun `typing offers crops and varieties from packets already in the box`() = runTest {
        seeds.addPacket(PacketDraft("Tomato", "Sungold", 2025, SeedAmount.Full, null, "", ""))
        seeds.addPacket(PacketDraft("Tomatillo", "", 2025, SeedAmount.Full, null, "", ""))

        // The form reads the crops once, as it opens.
        viewModel = PacketFormViewModel(seeds, GardenRepository(db, preferences).crops, clock)
        viewModels.put("later form", viewModel)

        // Each wait is for a state only the newest lookup writes. A replaced lookup can still be finishing on a
        // database thread here, unlike on the app's main thread, and would overwrite a newer one's suggestions.
        val crops = viewModel.uiState.first { it.cropSuggestions.size == 2 }.cropSuggestions
        viewModel.updateCrop("tomati")
        val narrowed = viewModel.uiState.first { it.cropSuggestions.size == 1 }.cropSuggestions
        viewModel.updateCrop("Tomato")
        val varieties = viewModel.uiState.first { it.varietySuggestions.isNotEmpty() }.varietySuggestions

        assertEquals(setOf("Tomato", "Tomatillo"), crops.map { it.name }.toSet())
        assertEquals(listOf("Tomatillo"), narrowed.map { it.name })
        assertEquals(listOf("Sungold"), varieties)
    }
}
