package com.gardeningapp.ui.history

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.plantFoot
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.message_clear_undone
import com.gardeningapp.shared.resources.message_harvest_deleted
import com.gardeningapp.shared.resources.message_harvest_updated
import com.gardeningapp.ui.harvests.HarvestSheet
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HistoryDetailsViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private fun details(repo: GardenRepository, plantingId: Long) =
        HistoryDetailsViewModel(repo, SeedRepository(db, repo.crops), plantingId, ::currentDate).also {
            viewModels.put("details", it)
        }

    @Test
    fun `notes saved elsewhere show up on the details`() = runTest {
        val repo = GardenRepository(db, preferences)
        val bedId = repo.addBed("Back fence", rowCount = 4, columnCount = 4, placement = BedPlacement(0, 0))
        val id = repo.plantFoot(
            bedId,
            0,
            0,
            "Kale",
            variety = null,
            plantedDate = LocalDate(2027, 5, 1),
            seedPacketId = null,
        )
        val viewModel = details(repo, id)

        repo.updateNotes(id, "Worms in September")

        val state = viewModel.uiState.first { it.entry?.planting?.notes != null }
        assertEquals("Worms in September", state.entry?.planting?.notes)
        assertEquals("Back fence", state.entry?.bedName)
    }

    @Test
    fun `a planting that doesn't exist loads as gone`() = runTest {
        val viewModel = details(GardenRepository(db, preferences), plantingId = 99)

        assertNull(viewModel.uiState.first { it.isLoaded }.entry)
    }

    private suspend fun plantSungold(repo: GardenRepository, packetId: Long? = null): Long {
        val bedId = repo.addBed("Back fence", rowCount = 4, columnCount = 4, placement = BedPlacement(0, 0))
        return repo.plantFoot(
            bedId,
            0,
            0,
            "Tomato",
            variety = "Sungold",
            plantedDate = LocalDate(2027, 5, 1),
            seedPacketId = packetId,
        )
    }

    @Test
    fun `a crop and variety with no packets can be renamed here, and the rename follows`() = runTest {
        val repo = GardenRepository(db, preferences)
        val viewModel = details(repo, plantSungold(repo))

        val loaded = viewModel.uiState.first { it.crop != null }
        assertTrue(loaded.canRenameCrop)
        assertTrue(loaded.canRenameVariety)
        viewModel.renameCrop("Tomatoes")
        viewModel.renameVariety("Sun Gold")

        // The two renames can save in either order, so the wait covers both.
        viewModel.uiState.first {
            it.entry?.planting?.variety == "Sun Gold" && it.entry.planting.cropName == "Tomatoes"
        }
    }

    @Test
    fun `a crop with packets is renamed from its sheet instead, and a variety too`() = runTest {
        val repo = GardenRepository(db, preferences)
        val packetId = SeedRepository(db, repo.crops)
            .addPacket(PacketDraft("Tomato", "Sungold", 2025, SeedAmount.Full, null, null, null))
        val viewModel = details(repo, plantSungold(repo, packetId))

        val state = viewModel.uiState.first { it.crop != null && it.seedPacket != null }

        assertFalse(state.canRenameCrop)
        assertFalse(state.canRenameVariety)
        assertEquals("Sungold", state.seedPacket?.variety)
    }

    @Test
    fun `a cleared planting offers Undo clear while its ground is free`() = runTest {
        val repo = GardenRepository(db, preferences)
        val id = plantSungold(repo)
        repo.clearSquare(id, LocalDate(2027, 6, 1), null)
        val viewModel = details(repo, id)
        viewModel.uiState.first { it.canUndoClear }

        viewModel.undoClear()
        val back = viewModel.uiState.first { it.message != null && it.entry?.planting?.removedDate == null }
        viewModel.undo(requireNotNull(back.message))

        assertEquals(Res.string.message_clear_undone, back.message.textRes)
        assertEquals(listOf("Sungold Tomato"), back.message.args)
        assertFalse(back.canUndoClear)
        viewModel.uiState.first { it.canUndoClear && it.message == null }
    }

    @Test
    fun `Undo clear hides once something else claims the ground`() = runTest {
        val repo = GardenRepository(db, preferences)
        val id = plantSungold(repo)
        repo.clearSquare(id, LocalDate(2027, 6, 1), null)
        val viewModel = details(repo, id)
        val bedId = viewModel.uiState.first { it.canUndoClear }.entry!!.planting.bedId

        repo.plantFoot(bedId, 0, 0, "Kale", plantedDate = LocalDate(2027, 6, 2))

        viewModel.uiState.first { !it.canUndoClear }
    }

    @Test
    fun `a variety with no packet can be renamed even when the crop has packets elsewhere`() = runTest {
        val repo = GardenRepository(db, preferences)
        SeedRepository(db, repo.crops).addPacket(PacketDraft("Tomato", "Roma", 2025, SeedAmount.Full, null, null, null))
        val viewModel = details(repo, plantSungold(repo))

        val state = viewModel.uiState.first { it.crop != null }

        assertFalse(state.canRenameCrop)
        assertTrue(state.canRenameVariety)
    }

    @Test
    fun `a cleared planting's harvest can be edited and deleted here`() = runTest {
        val repo = GardenRepository(db, preferences)
        val id = plantSungold(repo)
        repo.harvests.log(id, LocalDate(2027, 6, 1), null, LocalDate(2027, 6, 1))
        repo.clearSquare(id, LocalDate(2027, 6, 1), null)
        val viewModel = details(repo, id)
        val harvest = viewModel.uiState.first { it.harvests.isNotEmpty() && it.entry != null }.harvests.single()

        viewModel.harvests.edit(harvest)
        viewModel.uiState.first { it.harvestSheet is HarvestSheet.Open }
        viewModel.harvests.changeDetails("Sweet")
        viewModel.harvests.save()
        // The message comes after the sheet has closed; editing sooner would let that close take the new sheet.
        viewModel.uiState.first {
            it.harvests.singleOrNull()?.details == "Sweet" && it.message?.textRes == Res.string.message_harvest_updated
        }
        viewModel.harvests.edit(harvest)
        viewModel.harvests.askDelete()
        viewModel.uiState.first { (it.harvestSheet as? HarvestSheet.Open)?.isConfirmingDelete == true }
        viewModel.harvests.delete()

        val state = viewModel.uiState.first {
            it.harvests.isEmpty() && it.message?.textRes == Res.string.message_harvest_deleted
        }
        assertEquals(LocalDate(2027, 6, 1), state.entry?.planting?.removedDate)
    }
}
