package com.gardeningapp.ui.bed

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.BedPoint
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.plantFoot
import com.gardeningapp.ui.planting.PlantingForm
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.planting.form
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class BedSowingTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val today = LocalDate.of(2026, 12, 5)
    private val clock = Clock.fixed(today.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)

    private lateinit var repo: GardenRepository
    private lateinit var seeds: SeedRepository
    private lateinit var viewModel: BedViewModel
    private var bedId = 0L

    @Before
    fun createViewModel() = runTest {
        repo = GardenRepository(db, preferences)
        seeds = SeedRepository(db, repo.crops, clock)
        bedId = repo.addBed("Bed 2", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
        viewModel = BedViewModel(bedId, repo, seeds, clock)
        viewModels.put("bed", viewModel)
        viewModel.uiState.first { it.bed != null }
    }

    @After
    fun clearViewModels() = viewModels.clear()

    private fun tapGround(row: Int) = viewModel.tap(BedPoint(48, row * 96 + 48), reach = 0, target = 0)

    private suspend fun awaitForm(predicate: (PlantingForm) -> Boolean = { true }): PlantingForm {
        val state = viewModel.uiState.first { state -> state.overlay.form?.let(predicate) == true }
        return requireNotNull(state.overlay.form)
    }

    private suspend fun plantSown(row: Int, crop: String): Long {
        val id = repo.plant(
            bedId = bedId,
            area = BedArea.foot(row, 1),
            cropName = crop,
            sowing = Sowing.Sown,
            plantCount = null,
            plantedDate = today,
            seedPacketId = null,
        )
        viewModel.uiState.first { it.plantingById(id) != null }
        return id
    }

    private fun draft(variety: String) = PacketDraft(
        "Tomato",
        variety,
        year = 2025,
        amount = SeedAmount.Full,
        seedCount = null,
        source = null,
        notes = null,
    )

    @Test
    fun `a new planting's form names the bed and starts with neither sowing picked`() = runTest {
        tapGround(0)

        val form = awaitForm()

        assertEquals("Bed 2", form.bedName)
        assertNull(form.sowing)
        assertFalse(form.canSave)
    }

    @Test
    fun `a crop with no remembered sowing leaves Save off until one is picked`() = runTest {
        tapGround(0)
        viewModel.updateCropName("Bean")

        val form = awaitForm { it.cropName == "Bean" && it.packets.isEmpty() }
        assertNull(form.sowing)
        assertFalse(form.canSave)

        viewModel.updateSowing(Sowing.Sown)

        assertTrue(awaitForm { it.sowing == Sowing.Sown }.canSave)
    }

    @Test
    fun `a crop remembers how it was last sown or planted`() = runTest {
        plantSown(3, "Carrot")
        tapGround(0)

        viewModel.updateCropName("Carrot")

        assertEquals(Sowing.Sown, awaitForm { it.sowing != null }.sowing)
    }

    @Test
    fun `changing the crop re-applies the memory only until a sowing is picked`() = runTest {
        plantSown(3, "Carrot")
        repo.plantFoot(bedId, 4, 0, "Tomato", plantedDate = today)
        viewModel.uiState.first { it.plantings.size == 2 }
        tapGround(0)
        viewModel.updateCropName("Carrot")
        awaitForm { it.sowing == Sowing.Sown }

        viewModel.updateCropName("Tomato")
        assertEquals(Sowing.Planted, awaitForm { it.sowing == Sowing.Planted }.sowing)

        viewModel.updateSowing(Sowing.Sown)
        viewModel.updateCropName("Carrot")
        awaitForm { it.cropName == "Carrot" && it.packets.isEmpty() }
        viewModel.updateCropName("Tomato")
        assertEquals(Sowing.Sown, awaitForm { it.cropName == "Tomato" && it.cropSuggestions.isEmpty() }.sowing)
    }

    @Test
    fun `saving a sown planting leaves out the count and remembers the crop's sowing`() = runTest {
        tapGround(0)
        viewModel.updateCropName("Radish")
        viewModel.updateSowing(Sowing.Sown)
        viewModel.updatePlantCount(7)

        viewModel.save()

        val planting = viewModel.uiState.first { it.plantings.isNotEmpty() }.plantings.single()
        assertEquals(Sowing.Sown, planting.sowing)
        assertNull(planting.plantCount)
        assertEquals(Sowing.Sown, repo.crops.rememberedSowing("Radish"))
    }

    @Test
    fun `editing a planting can switch it to sown, which drops its count`() = runTest {
        val id = repo.plantFoot(bedId, 0, 0, "Radish", plantCount = 4, plantedDate = today)
        viewModel.uiState.first { it.plantings.isNotEmpty() }
        viewModel.select(id)
        viewModel.showDetails()
        viewModel.startEditing()
        assertEquals(Sowing.Planted, awaitForm { it.isEditing }.sowing)

        viewModel.updateSowing(Sowing.Sown)
        viewModel.save()

        val planting = viewModel.uiState.first { it.plantingById(id)?.sowing == Sowing.Sown }.plantingById(id)
        assertNull(planting?.plantCount)
        assertEquals(Sowing.Sown, repo.crops.rememberedSowing("Radish"))
    }

    @Test
    fun `a crop with no packets still offers the new packet button`() = runTest {
        tapGround(0)
        viewModel.updateCropName("Turnip")

        val form = awaitForm { it.cropName == "Turnip" }

        assertEquals(emptyList(), form.packets)
        viewModel.startNewPacket()
        assertIs<PlantingOverlay.NewPacket>(viewModel.uiState.first { it.overlay is PlantingOverlay.NewPacket }.overlay)
    }

    @Test
    fun `closing Add a packet returns to the form as it was`() = runTest {
        tapGround(0)
        viewModel.updateCropName("Tomato")
        viewModel.updateSowing(Sowing.Planted)
        val before = awaitForm { it.sowing == Sowing.Planted }
        viewModel.startNewPacket()
        viewModel.uiState.first { it.overlay is PlantingOverlay.NewPacket }

        viewModel.closeNewPacket()

        assertEquals(before, awaitForm())
    }

    @Test
    fun `a packet added from the form comes back picked, with its variety filled in`() = runTest {
        tapGround(0)
        viewModel.updateCropName("Tomato")
        viewModel.updateSowing(Sowing.Planted)
        awaitForm { it.sowing == Sowing.Planted }
        viewModel.startNewPacket()
        viewModel.uiState.first { it.overlay is PlantingOverlay.NewPacket }
        val packetId = seeds.addPacket(draft("Sungold"))

        viewModel.addNewPacket(packetId)

        val form = awaitForm { it.seedPacketId == packetId && it.packets.isNotEmpty() }
        assertEquals("Sungold", form.variety)
        assertEquals(packetId, form.pickedPacket?.id)
        assertEquals(Sowing.Planted, form.sowing)
    }

    @Test
    fun `clearing the picked packet brings the list back`() = runTest {
        val sungold = seeds.addPacket(draft("Sungold"))
        val cherokee = seeds.addPacket(draft("Cherokee Purple"))
        tapGround(0)
        viewModel.updateCropName("Tomato")
        awaitForm { it.packets.size == 2 }
        viewModel.pickPacket(sungold)
        assertEquals(sungold, awaitForm { it.seedPacketId == sungold }.pickedPacket?.id)

        viewModel.pickPacket(sungold)

        val form = awaitForm { it.seedPacketId == null }
        assertNull(form.pickedPacket)
        assertEquals(setOf(sungold, cherokee), form.packets.map { it.id }.toSet())
    }
}
