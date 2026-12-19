package com.gardeningapp.ui.yard

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.R
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.historyAt
import com.gardeningapp.data.plantFoot
import com.gardeningapp.ui.planting.PlantingForm
import com.gardeningapp.ui.planting.Square
import java.time.Clock
import java.time.Instant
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
class YardViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()

    private val today = LocalDate.of(2026, 12, 5)
    private val clock = Clock.fixed(today.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)

    private lateinit var repo: GardenRepository
    private lateinit var viewModel: YardViewModel
    private var bedId = 0L

    @Before
    fun createViewModel() = runTest {
        repo = GardenRepository(db, preferences)
        repo.markAddBedTipSeen()
        bedId = repo.addBed("Bed 1", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
        viewModel = YardViewModel(repo, SeedRepository(db, repo.crops, clock), clock)
        viewModels.put("yard", viewModel)
    }

    @After
    fun clearViewModels() = viewModels.clear()

    private fun square(row: Int, column: Int) = Square(bedId, row, column)

    private suspend fun awaitState(predicate: (YardUiState) -> Boolean): YardUiState =
        viewModel.uiState.first(predicate)

    private suspend fun awaitForm(predicate: (PlantingForm) -> Boolean = { true }): PlantingForm {
        val state = awaitState { state -> state.formOrNull()?.let(predicate) == true }
        return requireNotNull(state.formOrNull())
    }

    private fun YardUiState.formOrNull(): PlantingForm? = (overlay as? Overlay.Form)?.form

    private suspend fun plant(row: Int, column: Int, crop: String, plantedDate: LocalDate = today.minusDays(10)) {
        repo.plantFoot(
            bedId,
            row,
            column,
            crop,
            variety = null,
            plantCount = 1,
            plantedDate = plantedDate,
            seedPacketId = null,
        )
        awaitState { it.plantingAt(square(row, column)) != null }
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
    fun `tapping an empty square opens an empty form dated today`() = runTest {
        viewModel.selectSquare(square(1, 2))

        val form = awaitForm()
        assertEquals(square(1, 2), form.square)
        assertNull(form.editingPlantingId)
        assertEquals(today, form.plantedDate)
        assertEquals(1, form.plantCount)
        assertFalse(form.canSave)
    }

    @Test
    fun `clearing a square says where the crop went`() = runTest {
        plant(0, 0, "Garlic")
        viewModel.selectSquare(square(0, 0))
        viewModel.startClearing()

        viewModel.confirmClear()

        val message = awaitState { it.message != null }.message
        assertEquals(YardMessage(R.string.message_crop_cleared, "Garlic"), message)
    }

    @Test
    fun `notes typed in the clear sheet are kept when clearing is canceled`() = runTest {
        plant(0, 0, "Garlic")
        viewModel.selectSquare(square(0, 0))
        viewModel.startClearing()
        viewModel.updateClearNotes("Small bulbs")

        viewModel.cancelClearing()

        val state = awaitState { it.plantingAt(square(0, 0))?.notes == "Small bulbs" }
        assertEquals(Overlay.Details(square(0, 0)), state.overlay)
    }

    @Test
    fun `leaving the notes field saves them and leaves the sheet open`() = runTest {
        plant(0, 0, "Garlic")
        viewModel.selectSquare(square(0, 0))
        viewModel.startClearing()
        viewModel.updateClearNotes("Small bulbs")

        viewModel.saveClearNotes()

        val state = awaitState { it.plantingAt(square(0, 0))?.notes == "Small bulbs" }
        assertIs<Overlay.Clear>(state.overlay)
    }

    @Test
    fun `saving the form plants the square and closes the sheet`() = runTest {
        viewModel.selectSquare(square(0, 0))
        viewModel.updateCropName("Garlic")
        viewModel.updateVariety("Music")
        viewModel.updatePlantCount(9)

        viewModel.save()

        val state = awaitState { it.overlay == Overlay.None && it.plantingAt(square(0, 0)) != null }
        val planting = requireNotNull(state.plantingAt(square(0, 0)))
        assertEquals("Garlic", planting.cropName)
        assertEquals("Music", planting.variety)
        assertEquals(9, planting.plantCount)
        assertEquals(today, planting.plantedDate)
    }

    @Test
    fun `tapping a planted square shows its details`() = runTest {
        plant(2, 1, "Kale")

        viewModel.selectSquare(square(2, 1))

        assertEquals(Overlay.Details(square(2, 1)), awaitState { it.overlay !is Overlay.None }.overlay)
    }

    @Test
    fun `editing a planting saves the change and returns to its details`() = runTest {
        plant(2, 1, "Kale")
        viewModel.selectSquare(square(2, 1))
        viewModel.startEditing()
        assertEquals("Kale", awaitForm().cropName)

        viewModel.updateVariety("Lacinato")
        viewModel.save()

        awaitState { it.plantingAt(square(2, 1))?.variety == "Lacinato" }
        assertEquals(Overlay.Details(square(2, 1)), awaitState { it.overlay is Overlay.Details }.overlay)
    }

    @Test
    fun `clearing a square keeps its history with the chosen removal date`() = runTest {
        plant(3, 3, "Lettuce", plantedDate = today.minusDays(50))
        viewModel.selectSquare(square(3, 3))
        viewModel.startClearing()
        val clear = assertIs<Overlay.Clear>(awaitState { it.overlay is Overlay.Clear }.overlay)
        assertEquals(today, clear.removedDate)

        viewModel.updateRemovedDate(today.minusDays(2))
        viewModel.confirmClear()

        awaitState { it.plantings.isEmpty() && it.overlay == Overlay.None }
        assertEquals(today.minusDays(2), repo.historyAt(bedId, 3, 3).single().removedDate)
    }

    @Test
    fun `a removal date after today is held at today`() = runTest {
        plant(3, 3, "Lettuce", plantedDate = today.minusDays(50))
        viewModel.selectSquare(square(3, 3))
        viewModel.startClearing()
        awaitState { it.overlay is Overlay.Clear }
        viewModel.updateRemovedDate(today.minusDays(2))
        awaitState { (it.overlay as? Overlay.Clear)?.removedDate == today.minusDays(2) }

        viewModel.updateRemovedDate(today.plusDays(5))

        val clear = assertIs<Overlay.Clear>(awaitState { (it.overlay as? Overlay.Clear)?.removedDate == today }.overlay)
        assertEquals(today, clear.removedDate)
    }

    @Test
    fun `confirming a canceled plan after it went in fails instead of clearing it`() = runTest {
        var now = today.atStartOfDay(ZoneOffset.UTC).toInstant()
        val movingClock = object : Clock() {
            override fun getZone() = ZoneOffset.UTC

            override fun withZone(zone: java.time.ZoneId) = this

            override fun instant(): Instant = now
        }
        viewModel = YardViewModel(repo, SeedRepository(db, repo.crops, movingClock), movingClock)
        viewModels.put("yard", viewModel)
        plant(7, 0, "Peas", plantedDate = today.plusDays(1))
        viewModel.selectSquare(square(7, 0))
        viewModel.startClearing()
        awaitState { it.overlay is Overlay.Clear }

        now = now.plusSeconds(24 * 60 * 60)
        viewModel.refreshToday()
        viewModel.confirmClear()

        val clear = assertIs<Overlay.Clear>(awaitState { (it.overlay as? Overlay.Clear)?.errorRes != null }.overlay)
        assertEquals(R.string.error_clear_failed, clear.errorRes)
        assertNull(repo.historyAt(bedId, 7, 0).single().removedDate)
    }

    @Test
    fun `the clear sheet starts with the notes so far and saves the edited notes`() = runTest {
        repo.plantFoot(
            bedId, 3, 3, "Lettuce", null, 1,
            today.minusDays(
                50,
            ),
            notes = "Bolted early", seedPacketId = null,
        )
        awaitState { it.plantingAt(square(3, 3)) != null }
        viewModel.selectSquare(square(3, 3))
        viewModel.startClearing()
        val clear = assertIs<Overlay.Clear>(awaitState { it.overlay is Overlay.Clear }.overlay)
        assertEquals("Bolted early", clear.notes)

        viewModel.updateClearNotes("Bolted early. Plant in fall.")
        viewModel.confirmClear()

        awaitState { it.overlay == Overlay.None }
        assertEquals("Bolted early. Plant in fall.", repo.historyAt(bedId, 3, 3).single().notes)
    }

    @Test
    fun `notes typed into the clear sheet stop at the limit`() = runTest {
        plant(3, 3, "Lettuce", plantedDate = today.minusDays(50))
        viewModel.selectSquare(square(3, 3))
        viewModel.startClearing()
        awaitState { it.overlay is Overlay.Clear }

        viewModel.updateClearNotes("a".repeat(5_001))

        val clear =
            assertIs<Overlay.Clear>(awaitState { (it.overlay as? Overlay.Clear)?.notes?.length == 5_000 }.overlay)
        assertEquals(5_000, clear.notes.length)
    }

    @Test
    fun `the notes card opens the notes editor for that square`() = runTest {
        plant(3, 3, "Lettuce")
        viewModel.selectSquare(square(3, 3))

        viewModel.startEditingNotes()

        assertEquals(Overlay.Notes(square(3, 3)), awaitState { it.overlay is Overlay.Notes }.overlay)
    }

    @Test
    fun `clearing a planned planting starts at its planned date`() = runTest {
        val planned = today.plusDays(70)
        plant(7, 0, "Peas", plantedDate = planned)
        viewModel.selectSquare(square(7, 0))

        viewModel.startClearing()

        val clear = assertIs<Overlay.Clear>(awaitState { it.overlay is Overlay.Clear }.overlay)
        assertEquals(planned, clear.removedDate)
    }

    @Test
    fun `the form suggests crops and varieties used before`() = runTest {
        repo.plantFoot(bedId, 0, 0, "Tomato", "Sungold", 1, today, seedPacketId = null)
        repo.plantFoot(bedId, 0, 1, "Tomato", "Cherokee Purple", 1, today, seedPacketId = null)
        repo.plantFoot(bedId, 0, 2, "Turnip", null, 1, today, seedPacketId = null)
        viewModel.selectSquare(square(5, 3))

        viewModel.updateCropName("to")
        // Waits for exactly the expected chips, since the empty field first suggests every crop.
        awaitForm { it.cropName == "to" && it.cropSuggestions.map { crop -> crop.name } == listOf("Tomato") }

        viewModel.updateCropName("Tomato")
        val form = awaitForm { it.varietySuggestions.isNotEmpty() }
        assertEquals(emptyList(), form.cropSuggestions)
        assertEquals(listOf("Cherokee Purple", "Sungold"), form.varietySuggestions)
    }

    @Test
    fun `planting a square that filled up meanwhile shows an error`() = runTest {
        viewModel.selectSquare(square(4, 0))
        repo.plantFoot(bedId, 4, 0, "Carrot", null, 1, today, seedPacketId = null)
        viewModel.updateCropName("Onion")

        viewModel.save()

        val form = awaitForm { it.errorRes != null }
        assertEquals(R.string.error_square_occupied, form.errorRes)
        assertTrue(form.canSave)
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
        assertEquals(R.string.message_bed_added, state.message?.textRes)
        assertEquals("Bed 2", state.message?.argument)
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
    fun `plantings are grouped by bed and square`() = runTest {
        plant(1, 1, "Kale")

        val state = awaitState { it.plantings.isNotEmpty() }

        assertEquals(setOf(BedArea.foot(1, 1)), state.plantings.getValue(bedId).keys)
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
    fun `squares can't be opened while a bed is being edited`() = runTest {
        awaitState { it.beds.isNotEmpty() }
        viewModel.editBed(bedId)

        viewModel.selectSquare(square(0, 0))

        assertEquals(Overlay.None, viewModel.uiState.value.overlay)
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
        assertEquals(R.string.message_bed_overlap, state.message?.textRes)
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
        assertEquals(R.string.message_no_room_to_rotate, state.message?.textRes)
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
        assertEquals(R.string.error_bed_name_taken, rename.errorRes)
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
}
