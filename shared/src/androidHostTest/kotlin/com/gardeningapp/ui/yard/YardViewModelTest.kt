package com.gardeningapp.ui.yard

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.historyAt
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plantFoot
import com.gardeningapp.notifications.PlantingLink
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.error_bed_name_taken
import com.gardeningapp.shared.resources.message_bed_added
import com.gardeningapp.shared.resources.message_bed_overlap
import com.gardeningapp.shared.resources.message_no_room_to_rotate
import com.gardeningapp.testTiming
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.planting.form
import com.gardeningapp.ui.reminders.ReminderSheet
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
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
class YardViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()

    private val today = LocalDate(2026, 12, 5)
    private val clock = { today }

    private lateinit var repo: GardenRepository
    private lateinit var viewModel: YardViewModel
    private var bedId = 0L

    @Before
    fun createViewModel() = runTest {
        repo = GardenRepository(db, preferences)
        repo.markAddBedTipSeen()
        bedId = repo.addBed("Bed 1", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
        viewModel =
            YardViewModel(
                repo,
                SeedRepository(db, repo.crops, clock),
                ReminderRepository(db),
                clock,
                AnimationSettings(preferences),
                testTiming(db),
            )
        viewModels.put("yard", viewModel)
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private suspend fun awaitState(predicate: (YardUiState) -> Boolean): YardUiState =
        viewModel.uiState.first(predicate)

    private suspend fun plant(row: Int, column: Int, crop: String) {
        repo.plantFoot(bedId, row, column, crop, plantedDate = today.minusDays(10))
        awaitState { state -> state.plantings[bedId].orEmpty().any { it.area == BedArea.foot(row, column) } }
    }

    @Test
    fun `the yard loads its beds and plantings`() = runTest {
        plant(0, 0, "Garlic")

        val state = awaitState { it.isLoaded && it.plantings.isNotEmpty() }

        assertEquals(listOf("Bed 1"), state.beds.map { it.name })
        assertEquals(1, state.plantedCount)
        assertEquals(0, state.plannedCount)
    }

    @Test
    fun `holding open ground outlines a 4 by 8 bed centered there with the next default name`() = runTest {
        viewModel.startAdding(YardCell(20, 30))

        val adding = awaitState { (it.mode as? YardMode.Adding)?.name == "Bed 2" }.adding!!
        assertEquals(4, adding.columnCount)
        assertEquals(8, adding.rowCount)
        assertEquals(BedPlacement(18, 26), adding.placement)
    }

    @Test
    fun `the outline's size stays between 1 and 10 feet`() = runTest {
        viewModel.startAdding(YardCell(20, 30))
        awaitState { it.mode is YardMode.Adding }

        viewModel.resizeAdding(width = 0, length = 11)

        val adding = awaitState { it.adding?.rowCount == 10 }.adding!!
        assertEquals(1, adding.columnCount)
        assertEquals(10, adding.rowCount)
    }

    @Test
    fun `moving the outline over a bed turns off adding until it is clear`() = runTest {
        viewModel.startAdding(YardCell(20, 30))
        awaitState { it.mode is YardMode.Adding }
        val bed = awaitState { it.beds.isNotEmpty() }.beds.first()

        viewModel.moveAdding(bed.placement)

        assertFalse(awaitState { it.adding?.placement == bed.placement }.canAddBedHere)
        viewModel.moveAdding(BedPlacement(40, 40))
        assertTrue(awaitState { it.adding?.placement == BedPlacement(40, 40) }.canAddBedHere)
    }

    @Test
    fun `adding puts the bed where the outline is and opens its tray`() = runTest {
        viewModel.startAdding(YardCell(20, 30))
        awaitState { it.adding?.name == "Bed 2" }
        viewModel.resizeAdding(width = 2, length = 6)
        viewModel.moveAdding(BedPlacement(12, 14))

        viewModel.confirmAdding()

        val state = awaitState { it.beds.size == 2 && it.mode is YardMode.Editing }
        val added = state.beds.single { it.name == "Bed 2" }
        assertEquals(6, added.rowCount)
        assertEquals(2, added.columnCount)
        assertEquals(BedPlacement(12, 14), added.placement)
        assertEquals((state.mode as YardMode.Editing).bedId, added.id)
        assertEquals(Res.string.message_bed_added, state.message?.textRes)
        assertEquals("Bed 2", state.message?.args?.single())
    }

    @Test
    fun `an outline over a bed can't be added`() = runTest {
        viewModel.startAdding(YardCell(20, 30))
        awaitState { it.adding?.name == "Bed 2" }
        viewModel.moveAdding(awaitState { it.beds.isNotEmpty() }.beds.first().placement)
        awaitState { !it.canAddBedHere }

        viewModel.confirmAdding()

        // The failed add leaves the outline up, so the user can drag it clear.
        assertEquals(1, repo.observeYard().first().size)
        assertTrue(viewModel.uiState.value.mode is YardMode.Adding)
    }

    @Test
    fun `canceling goes back to the garden`() = runTest {
        viewModel.startAdding(YardCell(20, 30))
        awaitState { it.mode is YardMode.Adding }

        viewModel.cancelAdding()

        awaitState { it.mode == YardMode.Garden }
    }

    @Test
    fun `holding ground while a bed is being edited doesn't start an outline`() = runTest {
        val bed = awaitState { it.beds.isNotEmpty() }.beds.first()
        viewModel.editBed(bed.id)
        awaitState { it.mode is YardMode.Editing }

        viewModel.startAdding(YardCell(20, 30))

        assertTrue(viewModel.uiState.value.mode is YardMode.Editing)
    }

    @Test
    fun `the TalkBack action places the outline in open ground near the middle`() = runTest {
        val bed = awaitState { it.beds.isNotEmpty() }.beds.first()

        viewModel.startAddingInOpenGround(near = bed.footprint.let { YardCell(it.left + 1, it.top + 1) })

        val state = awaitState { it.mode is YardMode.Adding }
        assertTrue(state.canAddBedHere)
    }

    @Test
    fun `plantings are grouped by bed`() = runTest {
        plant(1, 1, "Kale")

        val state = awaitState { it.plantings.isNotEmpty() }

        assertEquals(listOf(BedArea.foot(1, 1)), state.plantings.getValue(bedId).map { it.area })
    }

    private suspend fun addSecondBed(x: Int = 10, rows: Int = 4, columns: Int = 4): Long =
        repo.addBed("Bed 2", rows, columns, BedPlacement(x, 0))

    // The state is combined across threads, so wait for it rather than read it straight after an action.
    private suspend fun awaitEditing(predicate: (YardMode.Editing) -> Boolean) {
        awaitState { state -> (state.mode as? YardMode.Editing)?.let(predicate) == true }
    }

    @Test
    fun `selecting a bed opens it for editing and finishing returns to the garden`() = runTest {
        awaitState { it.beds.isNotEmpty() }

        viewModel.editBed(bedId)
        awaitState { it.editingBed?.name == "Bed 1" }

        viewModel.finishEditing()
        awaitState { it.mode == YardMode.Garden }
    }

    @Test
    fun `selecting another bed switches the selection`() = runTest {
        val other = addSecondBed()
        awaitState { it.beds.size == 2 }
        viewModel.editBed(bedId)

        viewModel.editBed(other)

        awaitEditing { it.bedId == other }
    }

    @Test
    fun `dragging a bed onto free yard is valid and onto another bed is not`() = runTest {
        addSecondBed(x = 10)
        awaitState { it.beds.size == 2 }
        viewModel.editBed(bedId)

        viewModel.dragBed(bedId, BedPlacement(4, 0))
        awaitEditing { it.drag == BedDrag(BedPlacement(4, 0), isValid = true) }

        viewModel.dragBed(bedId, BedPlacement(8, 0))
        awaitEditing { it.drag == BedDrag(BedPlacement(8, 0), isValid = false) }
    }

    @Test
    fun `dropping a bed on free yard moves it`() = runTest {
        awaitState { it.beds.isNotEmpty() }
        viewModel.editBed(bedId)
        viewModel.dragBed(bedId, BedPlacement(20, 5))

        viewModel.dropBed()

        val state = awaitState {
            it.beds.single().placement == BedPlacement(20, 5) && (it.mode as? YardMode.Editing)?.drag == null
        }
        assertNull(state.message)
    }

    @Test
    fun `dropping a bed on another bed sends it back with a note`() = runTest {
        addSecondBed(x = 10)
        awaitState { it.beds.size == 2 }
        viewModel.editBed(bedId)
        viewModel.dragBed(bedId, BedPlacement(8, 0))

        viewModel.dropBed()

        val state = awaitState { it.message != null && (it.mode as? YardMode.Editing)?.drag == null }
        assertEquals(Res.string.message_bed_overlap, state.message?.textRes)
        assertEquals(BedPlacement(0, 0), state.beds.first { it.id == bedId }.placement)
    }

    @Test
    fun `rotating turns the bed about its center`() = runTest {
        awaitState { it.beds.isNotEmpty() }
        viewModel.editBed(bedId)

        viewModel.rotateBed()

        val turned = awaitState { it.beds.single().placement.quarterTurns == 1 }.beds.single()
        assertEquals(BedPlacement(-2, 2, 1), turned.placement)
    }

    @Test
    fun `rotating into another bed says there's no room and changes nothing`() = runTest {
        addSecondBed(x = 5, rows = 10, columns = 4)
        awaitState { it.beds.size == 2 }
        viewModel.editBed(bedId)

        viewModel.rotateBed()

        val state = awaitState { it.message != null }
        assertEquals(Res.string.message_no_room_to_rotate, state.message?.textRes)
        assertEquals(0, state.beds.first { it.id == bedId }.placement.quarterTurns)
    }

    @Test
    fun `renaming to another bed's name keeps the dialog open with an error`() = runTest {
        addSecondBed()
        awaitState { it.beds.size == 2 }
        viewModel.editBed(bedId)
        viewModel.startRenamingBed()

        viewModel.updateRename("bed 2")
        viewModel.confirmRename()

        val rename =
            assertIs<Overlay.RenameBed>(awaitState { (it.overlay as? Overlay.RenameBed)?.errorRes != null }.overlay)
        assertEquals(Res.string.error_bed_name_taken, rename.errorRes)
    }

    @Test
    fun `renaming trims the name and closes the dialog`() = runTest {
        awaitState { it.beds.isNotEmpty() }
        viewModel.editBed(bedId)

        viewModel.startRenamingBed()
        awaitState { it.overlay == Overlay.RenameBed(bedId, "Bed 1") }
        viewModel.updateRename("  Garlic bed ")
        viewModel.confirmRename()

        awaitState { it.overlay == Overlay.None && it.beds.single().name == "Garlic bed" }
    }

    @Test
    fun `a blank name can't be saved`() = runTest {
        awaitState { it.beds.isNotEmpty() }
        viewModel.editBed(bedId)
        viewModel.startRenamingBed()
        viewModel.updateRename("   ")

        viewModel.confirmRename()

        awaitState { it.overlay is Overlay.RenameBed }
        assertEquals("Bed 1", repo.observeYard().first().single().name)
    }

    @Test
    fun `names stop at 30 characters`() = runTest {
        awaitState { it.beds.isNotEmpty() }
        viewModel.editBed(bedId)
        viewModel.startRenamingBed()

        viewModel.updateRename("x".repeat(40))

        val state = awaitState { (it.overlay as? Overlay.RenameBed)?.name?.length == 30 }
        assertEquals(30, (state.overlay as Overlay.RenameBed).name.length)
    }

    @Test
    fun `dismissing the note clears it`() = runTest {
        viewModel.startAdding(YardCell(20, 30))
        awaitState { it.adding?.name == "Bed 2" }
        viewModel.confirmAdding()
        awaitState { it.message != null }

        viewModel.dismissMessage()

        assertNull(awaitState { it.message == null }.message)
    }

    @Test
    fun `a notification opens its planting, and Remind me later that reminder's calendar`() = runTest {
        plant(0, 0, "Garlic")
        val planting = awaitState { it.isLoaded }.plantings.getValue(bedId).single()
        val harvest = awaitState { it.reminderBook.of(planting.id).isNotEmpty() }
            .reminderBook.of(planting.id).first { it.type == ReminderType.Harvest }

        viewModel.open(PlantingLink(planting.id, harvest.id))

        val state = awaitState { it.reminderSheet is ReminderSheet.Edit }
        assertEquals(planting.id, (state.plantingOverlay as PlantingOverlay.Details).plantingId)
        assertEquals(ReminderType.Harvest, (state.reminderSheet as ReminderSheet.Edit).form.type)
    }

    @Test
    fun `a notification leaves a half-filled planting form open`() = runTest {
        plant(0, 0, "Garlic")
        val state = awaitState { it.isLoaded && it.plantings[bedId]?.size == 1 }
        val planting = state.plantings.getValue(bedId).single()
        viewModel.editor.startPlanting(state.beds.single(), BedArea.foot(1, 0))
        viewModel.editor.updateCropName("Leek")
        awaitState { it.plantingOverlay.form?.cropName == "Leek" }

        viewModel.open(PlantingLink(planting.id)).join()
        viewModel.editor.updateCropName("Leeks")

        // Only a form still open can take more typing.
        awaitState { it.plantingOverlay.form?.cropName == "Leeks" }
    }

    @Test
    fun `a notification for another garden keeps her in this one with her form open`() = runTest {
        val plot = repo.gardens.add("Plot")
        repo.gardens.show(plot)
        val plotBed = repo.addBed("P", 4, 4, BedPlacement(0, 0))
        repo.plant(plotBed, BedArea.foot(0, 0), "Kale", plantedDate = today, seedPacketId = null, today = today)
        val there = repo.observeAllPlantings().first().single { it.bedId == plotBed }
        repo.gardens.show(repo.gardens.all.first().first().id)
        val state = awaitState { it.isLoaded && it.beds.any { bed -> bed.id == bedId } }
        viewModel.editor.startPlanting(state.beds.single(), BedArea.foot(1, 0))
        viewModel.editor.updateCropName("Leek")
        awaitState { it.plantingOverlay.form?.cropName == "Leek" }

        viewModel.open(PlantingLink(there.id)).join()
        viewModel.editor.updateCropName("Leeks")

        awaitState { it.plantingOverlay.form?.cropName == "Leeks" }
        assertNotEquals(plot, repo.gardens.openGarden.first()?.id)
    }

    @Test
    fun `a notification for a planting cleared since just leaves the map`() = runTest {
        plant(0, 0, "Garlic")
        val planting = awaitState { it.isLoaded }.plantings.getValue(bedId).single()
        repo.clearSquare(planting.id, today, notes = null)

        viewModel.open(PlantingLink(planting.id))

        assertEquals(PlantingOverlay.None, awaitState { it.plantingById(planting.id) == null }.plantingOverlay)
    }

    @Test
    fun `notifications are asked about once the planting form has closed`() = runTest {
        val bed = awaitState { it.isLoaded && it.beds.isNotEmpty() }.beds.single()

        viewModel.editor.startPlanting(bed, BedArea.foot(0, 0))
        viewModel.editor.updateCropName("Garlic")
        viewModel.editor.updateSowing(Sowing.Planted)
        assertFalse(viewModel.uiState.value.isAskDue)
        viewModel.editor.save()

        awaitState { it.isAskDue && it.plantingOverlay == PlantingOverlay.None }
    }
}
