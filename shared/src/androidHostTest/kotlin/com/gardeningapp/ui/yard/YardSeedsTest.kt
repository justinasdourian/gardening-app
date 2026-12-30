package com.gardeningapp.ui.yard

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.BedPoint
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.DayRange
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.GrowingInfo
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plantFoot
import com.gardeningapp.data.plusDays
import com.gardeningapp.testTiming
import com.gardeningapp.ui.planting.PlantingForm
import com.gardeningapp.ui.planting.PlantingOverlay
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class YardSeedsTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val today = LocalDate(2026, 12, 5)
    private val clock = { today }

    private lateinit var repo: GardenRepository
    private lateinit var seeds: SeedRepository
    private lateinit var viewModel: YardViewModel
    private var bedId = 0L
    private var sungold = 0L
    private var cherokee = 0L

    @Before
    fun createViewModel() = runTest {
        repo = GardenRepository(db, preferences)
        repo.markAddBedTipSeen()
        seeds = SeedRepository(db, repo.crops, clock)
        bedId = repo.addBed("Bed 1", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
        sungold = seeds.addPacket(draft("Sungold", seedCount = 30))
        cherokee = seeds.addPacket(draft("Cherokee Purple"))
        seeds.addPacket(draft("Old Stock", amount = SeedAmount.Empty))
        viewModel =
            YardViewModel(repo, seeds, ReminderRepository(db), clock, AnimationSettings(preferences), testTiming(db))
        viewModels.put("yard", viewModel)
        viewModel.uiState.first { it.bedById(bedId) != null }
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private fun draft(variety: String, amount: SeedAmount = SeedAmount.Full, seedCount: Int? = null) = PacketDraft(
        "Tomato",
        variety,
        year = 2025,
        amount = amount,
        seedCount = seedCount,
        source = null,
        notes = null,
    )

    /** Taps the middle of the whole foot at [row] of the first column, then Next, which opens its form. */
    private fun tapGround(row: Int) {
        viewModel.selection.tapGround(bedId, BedPoint(48, row * 96 + 48), reach = 0, target = 0)
        viewModel.selection.next()
    }

    private suspend fun awaitForm(predicate: (PlantingForm) -> Boolean = { true }): PlantingForm {
        val state = viewModel.uiState.first { state ->
            (state.plantingOverlay as? PlantingOverlay.Form)?.form?.let(predicate) ==
                true
        }
        return (state.plantingOverlay as PlantingOverlay.Form).form
    }

    private suspend fun plantFrom(row: Int, packetId: Long, on: LocalDate = today) {
        tapGround(row)
        viewModel.editor.updateCropName("Tomato")
        awaitForm { it.packets.isNotEmpty() }
        viewModel.editor.updateSowing(Sowing.Planted)
        viewModel.editor.pickPacket(packetId)
        viewModel.editor.updatePlantedDate(on)
        viewModel.editor.save()
    }

    @Test
    fun `editing a packet's growing info reaches the map`() = runTest {
        val growing = GrowingInfo(daysToMaturity = DayRange(80))

        seeds.updatePacket(sungold, draft("Sungold").copy(growing = growing))

        val state = viewModel.uiState.first { it.packets[sungold]?.growing == growing }
        assertEquals("Sungold", state.packets.getValue(sungold).variety)
    }

    @Test
    fun `a crop with packets offers the ones not used up, newest first`() = runTest {
        tapGround(0)
        viewModel.editor.updateCropName("Tomato")

        val form = awaitForm { it.packets.isNotEmpty() }

        assertEquals(listOf(cherokee, sungold), form.packets.map { it.id })
    }

    @Test
    fun `a crop with no packets offers none`() = runTest {
        repo.plantFoot(bedId, 5, 0, "Turnip", null, 1, today, seedPacketId = null)
        tapGround(0)
        viewModel.editor.updateCropName("Turnip")

        assertEquals(emptyList(), awaitForm { it.cropName == "Turnip" }.packets)
    }

    @Test
    fun `picking a packet fills the variety and changing the variety or crop drops the pick`() = runTest {
        tapGround(0)
        viewModel.editor.updateCropName("Tomato")
        awaitForm { it.packets.isNotEmpty() }

        viewModel.editor.pickPacket(sungold)
        val picked = awaitForm { it.seedPacketId == sungold }
        assertEquals("Sungold", picked.variety)

        viewModel.editor.updateVariety("Sungold Select")
        assertNull(awaitForm { it.variety == "Sungold Select" }.seedPacketId)

        viewModel.editor.pickPacket(sungold)
        awaitForm { it.seedPacketId == sungold }
        viewModel.editor.updateCropName("Tomatillo")
        assertNull(awaitForm { it.cropName == "Tomatillo" }.seedPacketId)
    }

    @Test
    fun `tapping the picked packet again unpicks it`() = runTest {
        tapGround(0)
        viewModel.editor.updateCropName("Tomato")
        awaitForm { it.packets.isNotEmpty() }
        viewModel.editor.pickPacket(sungold)
        awaitForm { it.seedPacketId == sungold }

        viewModel.editor.pickPacket(sungold)

        assertNull(awaitForm { it.seedPacketId == null && it.variety == "Sungold" }.seedPacketId)
    }

    @Test
    fun `planting from a packet links it and asks how much is left`() = runTest {
        plantFrom(0, sungold)

        val left =
            assertIs<PlantingOverlay.AmountLeft>(
                viewModel.uiState.first {
                    it.plantingOverlay is PlantingOverlay.AmountLeft
                }.plantingOverlay,
            )
        assertEquals(sungold, left.packet.id)
        val planted = viewModel.uiState.first { it.plantings.isNotEmpty() }.plantings.getValue(bedId).single()
        assertEquals(sungold, planted.seedPacketId)

        viewModel.editor.updateAmountLeft(SeedAmount.Low)
        viewModel.editor.saveAmountLeft()

        viewModel.uiState.first { it.plantingOverlay == PlantingOverlay.None }
        assertEquals(SeedAmount.Low, seeds.observePacket(sungold).first { it?.amount == SeedAmount.Low }?.amount)
    }

    @Test
    fun `skipping leaves the amount and a second planting that day doesn't ask again`() = runTest {
        plantFrom(0, sungold)
        viewModel.uiState.first { it.plantingOverlay is PlantingOverlay.AmountLeft }
        viewModel.editor.dismiss()

        plantFrom(1, sungold)

        viewModel.uiState.first { it.plantingOverlay == PlantingOverlay.None && it.plantings[bedId]?.size == 2 }
        assertEquals(SeedAmount.Full, seeds.observePacket(sungold).first()?.amount)
    }

    @Test
    fun `a planned planting doesn't ask how much is left`() = runTest {
        plantFrom(0, sungold, on = today.plusDays(10))

        viewModel.uiState.first { it.plantingOverlay == PlantingOverlay.None && it.plantings.isNotEmpty() }
        assertEquals(true, seeds.claimAmountPrompt(sungold, today))
    }

    @Test
    fun `editing a planting can link a packet without asking`() = runTest {
        val id = repo.plantFoot(bedId, 0, 0, "Tomato", "Sungold", 1, today.minusDays(3), seedPacketId = null)
        viewModel.uiState.first { it.plantings.isNotEmpty() }
        viewModel.selection.select(id)
        viewModel.selection.showDetails()
        viewModel.editor.startEditing()
        awaitForm { it.packets.isNotEmpty() }

        viewModel.editor.pickPacket(sungold)
        viewModel.editor.save()

        assertIs<PlantingOverlay.Details>(
            viewModel.uiState.first {
                it.plantingOverlay is PlantingOverlay.Details
            }.plantingOverlay,
        )
        assertEquals(sungold, repo.getPlanting(id)?.seedPacketId)
    }
}
