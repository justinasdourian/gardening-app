package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.DayRange
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.scan.ScannedPacket
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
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

/** The duplicate matches and Scan to fill. */
@RunWith(RobolectricTestRunner::class)
class PacketFormExtrasViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val clock = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC)
    private val scan = ScannedPacket(
        source = "Burpee",
        crop = "Beet",
        variety = "Golden",
        year = 2026,
        seedCount = 30,
        daysToMaturity = DayRange(60, 70),
        spacing = "4 in",
    )

    private lateinit var seeds: SeedRepository
    private lateinit var garden: GardenRepository

    @Before
    fun createRepositories() {
        garden = GardenRepository(db, preferences)
        seeds = SeedRepository(db, garden.crops, clock)
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private suspend fun add(variety: String? = "Sungold", year: Int? = 2025): Long =
        seeds.addPacket(PacketDraft("Tomato", variety, year, SeedAmount.Some, null, "Saved seed", null))

    private fun adding(): PacketFormViewModel =
        PacketFormViewModel(seeds, garden.crops, clock).also { viewModels.put("add", it) }

    private suspend fun editing(id: Long): PacketFormViewModel {
        val viewModel = PacketFormViewModel(seeds, garden.crops, clock, id)
        viewModels.put("edit-$id", viewModel)
        viewModel.uiState.first { it.cropName.isNotEmpty() }
        return viewModel
    }

    @Test
    fun `matches follow the crop and variety as they are typed`() = runTest {
        val id = add()
        val viewModel = adding()

        viewModel.updateCrop("tomato")
        viewModel.updateVariety("sungold")

        assertEquals(listOf(id), viewModel.uiState.first { it.matches.isNotEmpty() }.matches.map { it.id })
        viewModel.updateVariety("Roma")
        assertTrue(viewModel.uiState.first { it.matches.isEmpty() }.matches.isEmpty())
    }

    @Test
    fun `editing a packet doesn't count itself as a match`() = runTest {
        val edited = add(year = 2026)
        val other = add(year = 2024)

        val viewModel = editing(edited)

        assertEquals(listOf(other), viewModel.uiState.first { it.matches.isNotEmpty() }.matches.map { it.id })
    }

    @Test
    fun `scan to fill takes only the blank fields and tags them`() = runTest {
        val viewModel = editing(add())

        viewModel.applyScan(scan, scanId = 1, onlyBlank = true)

        val form = viewModel.uiState.value
        assertEquals("Tomato", form.cropName)
        assertEquals("Sungold", form.variety)
        assertEquals("2025", form.yearText)
        assertEquals("Saved seed", form.source)
        assertEquals("30", form.countText)
        assertEquals("60–70", form.growing.daysToMaturity)
        val added = requireNotNull(form.added)
        assertEquals(3, added.filledCount())
        assertEquals("", added.source)
        assertNull(form.scanReport)
        assertTrue(viewModel.hasUnsavedInput)
    }

    @Test
    fun `scanning to fill again never replaces what the packet or the gardener had`() = runTest {
        val viewModel = editing(add())
        viewModel.applyScan(scan.copy(source = "Saved seed"), scanId = 1, onlyBlank = true)
        viewModel.updateCount("12")

        viewModel.applyScan(scan.copy(source = "Burpee", seedCount = 40, spacing = "6 in"), 2, onlyBlank = true)

        val form = viewModel.uiState.value
        assertEquals("Saved seed", form.source)
        assertEquals("12", form.countText)
        assertEquals("6 in", form.growing.spacing)
        assertEquals("", requireNotNull(form.added).countText)
    }

    @Test
    fun `a scan that finds nothing blank fills nothing`() = runTest {
        val viewModel = editing(add())

        viewModel.applyScan(ScannedPacket(source = "Burpee", year = 2026), scanId = 1, onlyBlank = true)

        assertEquals(0, requireNotNull(viewModel.uiState.value.added).filledCount())
    }
}
