package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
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
class PacketSheetViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val clock = Clock.fixed(Instant.parse("2026-06-01T12:00:00Z"), ZoneOffset.UTC)

    private lateinit var garden: GardenRepository
    private lateinit var seeds: SeedRepository

    @Before
    fun createRepositories() {
        garden = GardenRepository(db, preferences)
        seeds = SeedRepository(db, garden.crops, clock)
    }

    @After
    fun clearViewModels() = viewModels.clear()

    private suspend fun sheetFor(variety: String = "Sungold"): PacketSheetViewModel {
        val id = seeds.addPacket(PacketDraft("Tomato", variety, 2025, SeedAmount.Full, 30, "Baker Creek", null))
        return PacketSheetViewModel(seeds, id, clock).also { viewModels.put("sheet-$id", it) }
    }

    private suspend fun PacketSheetViewModel.await(predicate: (PacketSheetUiState) -> Boolean) =
        uiState.first(predicate)

    @Test
    fun `the sheet shows its packet`() = runTest {
        val sheet = sheetFor()

        val state = sheet.await { it.isLoaded }

        assertEquals("Sungold", state.details?.packet?.variety)
        assertTrue(state.canDelete)
    }

    @Test
    fun `an amount changed elsewhere updates the sheet`() = runTest {
        val sheet = sheetFor()
        sheet.await { it.isLoaded }

        seeds.setAmount(sheet.uiState.value.details!!.packet.id, SeedAmount.Low)

        assertEquals(
            SeedAmount.Low,
            sheet.await {
                it.details?.packet?.amount == SeedAmount.Low
            }.details?.packet?.amount,
        )
    }

    @Test
    fun `deleting a packet nothing was planted from closes the sheet`() = runTest {
        val sheet = sheetFor()
        sheet.await { it.isLoaded }

        sheet.delete()

        assertTrue(sheet.await { it.isGone }.isGone)
        assertTrue(seeds.observePackets().first().isEmpty())
    }

    @Test
    fun `a packet that was planted from can't be deleted`() = runTest {
        val sheet = sheetFor()
        val bedId = garden.addBed("Herbs", 4, 4, BedPlacement(0, 0))
        val packetId = seeds.observePackets().first().single().id
        garden.plantFoot(bedId, 0, 0, "Tomato", plantedDate = LocalDate.of(2026, 5, 1), seedPacketId = packetId)
        val state = sheet.await { it.details?.plantedFrom?.size == 1 }

        sheet.delete()

        assertFalse(state.canDelete)
        assertEquals(1, seeds.observePackets().first().size)
    }
}
