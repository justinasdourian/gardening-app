package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.DayRange
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.scan.ScannedPacket
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Filling the packet form from a scan. */
@RunWith(RobolectricTestRunner::class)
class PacketFormScanTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val clock = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC)
    private val packet = ScannedPacket(
        source = "Burpee",
        crop = "Beet",
        variety = "Golden",
        year = 2027,
        daysToMaturity = DayRange(60, 70),
        spacing = "4 in",
        notes = "Full sun",
    )

    private lateinit var viewModel: PacketFormViewModel

    @Before
    fun createViewModel() {
        val crops = GardenRepository(db, preferences).crops
        viewModel = PacketFormViewModel(SeedRepository(db, crops, clock), crops, clock)
        viewModels.put("form", viewModel)
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    @Test
    fun `a scan fills the fields as if typed`() {
        viewModel.applyScan(packet, scanId = 1)

        val form = viewModel.uiState.value
        assertEquals("Beet", form.cropName)
        assertEquals("Golden", form.variety)
        assertEquals("2027", form.yearText)
        assertEquals("Burpee", form.source)
        assertEquals("60–70", form.growing.daysToMaturity)
        assertEquals("4 in", form.growing.spacing)
        assertEquals("Full sun", form.notes)
    }

    @Test
    fun `a scan lists what it couldn't read, leaving out the seed count`() {
        viewModel.applyScan(packet, scanId = 1)

        val report = requireNotNull(viewModel.uiState.value.scanReport)
        assertFalse(report.isCropMissing)
        assertEquals(listOf(ScanField.DaysToEmerge, ScanField.PlantingDepth), report.unread)
    }

    @Test
    fun `a scan with no crop says so and moves the cursor there`() {
        viewModel.applyScan(packet.copy(crop = null), scanId = 1)

        assertTrue(requireNotNull(viewModel.uiState.value.scanReport).isCropMissing)
        assertEquals(1, viewModel.uiState.value.cropFocusTick)
    }

    @Test
    fun `a scanned form closes without asking until it is edited`() {
        viewModel.applyScan(packet, scanId = 1)
        assertFalse(viewModel.hasUnsavedInput)

        viewModel.updateSource("Saved seed")

        assertTrue(viewModel.hasUnsavedInput)
    }

    @Test
    fun `scanning again replaces scanned values and keeps the gardener's edits`() {
        viewModel.applyScan(packet, scanId = 1)
        viewModel.updateVariety("Detroit")

        viewModel.applyScan(packet.copy(variety = "Chioggia", year = 2026, source = null), scanId = 2)

        val form = viewModel.uiState.value
        assertEquals("Detroit", form.variety)
        assertEquals("2026", form.yearText)
        assertEquals("Burpee", form.source)
        assertTrue(viewModel.hasUnsavedInput)
    }

    @Test
    fun `the same scan is applied only once`() {
        viewModel.applyScan(packet, scanId = 1)
        viewModel.updateYear("")

        viewModel.applyScan(packet, scanId = 1)

        assertEquals("", viewModel.uiState.value.yearText)
    }
}
