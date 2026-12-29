package com.gardeningapp.ui.seeds

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CropSheetViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()

    @After
    fun clearViewModels() = viewModels.clear()

    @Test
    fun `renaming the crop changes its sheet and reports the new name`() = runTest {
        val garden = GardenRepository(db, preferences)
        val seeds = SeedRepository(db, garden.crops)
        val packetId = seeds.addPacket(PacketDraft("Tomatoe", "Sungold", 2025, SeedAmount.Full, null, null, null))
        val cropId = seeds.observePackets().first().single { it.id == packetId }.cropId
        val viewModel = CropSheetViewModel(garden.crops, cropId).also { viewModels.put("crop", it) }
        val renamed = CompletableDeferred<Unit>()

        viewModel.rename("Tomato") { renamed.complete(Unit) }

        renamed.await()
        val state = viewModel.uiState.first { it.details?.name == "Tomato" }
        assertEquals(listOf("Sungold"), state.details?.varieties?.map { it.name })
    }

    @Test
    fun `a name another crop already has changes nothing`() = runTest {
        val garden = GardenRepository(db, preferences)
        val seeds = SeedRepository(db, garden.crops)
        val packetId = seeds.addPacket(PacketDraft("Pepper", null, null, SeedAmount.Full, null, null, null))
        seeds.addPacket(PacketDraft("Tomato", null, null, SeedAmount.Full, null, null, null))
        val cropId = seeds.observePackets().first().single { it.id == packetId }.cropId
        val viewModel = CropSheetViewModel(garden.crops, cropId).also { viewModels.put("crop", it) }
        val renamedTo = mutableListOf<String>()
        val renamedToCapsicum = CompletableDeferred<Unit>()

        viewModel.rename("tomato") { renamedTo += "tomato" }
        viewModel.rename("Capsicum") {
            renamedTo += "Capsicum"
            renamedToCapsicum.complete(Unit)
        }

        renamedToCapsicum.await()
        assertEquals(listOf("Capsicum"), renamedTo)
    }
}
