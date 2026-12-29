package com.gardeningapp.ui.yard

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.BedPoint
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.historyAt
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plantFoot
import com.gardeningapp.data.plusDays
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.error_areas_overlap
import com.gardeningapp.shared.resources.error_cancel_plan_failed
import com.gardeningapp.shared.resources.error_move_failed
import com.gardeningapp.shared.resources.error_resize_failed
import com.gardeningapp.shared.resources.message_areas_overlap
import com.gardeningapp.shared.resources.message_crop_added
import com.gardeningapp.shared.resources.message_crop_cleared
import com.gardeningapp.testTiming
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.planting.PlantingForm
import com.gardeningapp.ui.planting.PlantingOverlay
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.CountDownLatch
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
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
class YardPlantingTest : DatabaseTestBase() {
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

    /**
     * Waits for the form, and for a new planting's outline behind it: the two reach the state separately, and a
     * database emission on another thread can show the form first.
     */
    private suspend fun awaitForm(predicate: (PlantingForm) -> Boolean = { true }): PlantingForm {
        val state = awaitState { state ->
            val form = state.formOrNull() ?: return@awaitState false
            (form.isEditing || state.newPlanting != null) && predicate(form)
        }
        return requireNotNull(state.formOrNull())
    }

    private fun YardUiState.formOrNull(): PlantingForm? = (plantingOverlay as? PlantingOverlay.Form)?.form

    /** The middle of the whole foot at [row] and [column], in bed units. */
    private fun middleOf(row: Int, column: Int) = BedPoint(column * 96 + 48, row * 96 + 48)

    private fun tap(point: BedPoint, target: Int = 0) =
        viewModel.selection.tapGround(bedId, point, reach = 0, target = target)

    /** Taps the foot at [row] and [column] of open ground, then Next, which opens its form. */
    private suspend fun tapGround(row: Int, column: Int) {
        awaitState { it.bedById(bedId) != null }
        tap(middleOf(row, column))
        viewModel.selection.next()
    }

    private val YardUiState.selectedId: Long? get() = selected?.id

    /** Keeps a transaction open, so nothing else is written until the returned latch is counted down. */
    private fun holdDatabaseWrites(): CountDownLatch {
        val held = CountDownLatch(1)
        val release = CountDownLatch(1)
        db.transactionExecutor.execute {
            db.runInTransaction {
                held.countDown()
                release.await()
            }
        }
        held.await()
        return release
    }

    private suspend fun markPlanted(plantingId: Long, day: LocalDate) {
        val reminders = ReminderRepository(db)
        val plan = reminders.observeReminders().first { rows -> rows.any { it.plantingId == plantingId } }
            .single { it.plantingId == plantingId && it.type == ReminderType.Plant }
        reminders.markDone(listOf(plan.id), day, day)
    }

    private suspend fun plant(row: Int, column: Int, crop: String, plantedDate: LocalDate = today.minusDays(10)): Long {
        val id = repo.plantFoot(bedId, row, column, crop, plantedDate = plantedDate, today = today)
        awaitState { state -> state.plantingById(id) != null }
        return id
    }

    private suspend fun showDetailsOf(id: Long) {
        viewModel.selection.select(id)
        viewModel.selection.showDetails()
        awaitState { it.plantingOverlay is PlantingOverlay.Details }
    }

    @Test
    fun `tapping open ground opens the tray with a one foot planting, and no form yet`() = runTest {
        awaitState { it.bedById(bedId) != null }

        tap(BedPoint(150, 250))

        val state = awaitState { it.newPlanting != null }
        assertEquals(BedArea(102, 202, 96, 96), state.newPlanting?.area)
        assertEquals(PlantingOverlay.None, state.plantingOverlay)
        assertTrue(state.isTrayOpen)
    }

    @Test
    fun `Next opens a form for that area dated today`() = runTest {
        tapGround(1, 1)

        val form = awaitForm()

        assertEquals(BedArea.foot(1, 1), form.area)
        assertEquals(bedId, form.bedId)
        assertNull(form.editingPlantingId)
        assertEquals(today, form.plantedDate)
        assertFalse(form.canSave)
    }

    @Test
    fun `a resized new planting is what the form plants`() = runTest {
        awaitState { it.bedById(bedId) != null }
        tap(middleOf(0, 0))

        viewModel.selection.resizeNew(BedArea(0, 0, 200, 96))
        viewModel.selection.next()

        assertEquals(BedArea(0, 0, 200, 96), awaitForm().area)
    }

    @Test
    fun `canceling the form goes back to the outline and plants nothing`() = runTest {
        tapGround(1, 1)
        awaitForm()

        viewModel.editor.cancelForm()

        val state = awaitState { it.plantingOverlay == PlantingOverlay.None }
        assertEquals(BedArea.foot(1, 1), state.newPlanting?.area)
        assertTrue(state.plantings.isEmpty())
    }

    @Test
    fun `canceling the tray drops the outline`() = runTest {
        awaitState { it.bedById(bedId) != null }
        tap(middleOf(1, 1))

        viewModel.selection.deselect()

        assertNull(awaitState { !it.isTrayOpen }.newPlanting)
    }

    @Test
    fun `saving the form plants the area, says so and closes the sheet and tray`() = runTest {
        tapGround(0, 0)
        awaitForm()
        viewModel.editor.updateCropName("Bean")
        viewModel.editor.updateVariety("Provider")
        viewModel.editor.updateSowing(Sowing.Planted)
        viewModel.editor.updatePlantCount(9)

        viewModel.editor.save()

        val state = awaitState { it.plantingOverlay == PlantingOverlay.None && it.plantings.isNotEmpty() }
        val planting = state.plantings.getValue(bedId).single()
        assertEquals(BedArea.foot(0, 0), planting.area)
        assertEquals("Bean", planting.cropName)
        assertEquals("Provider", planting.variety)
        assertEquals(9, planting.plantCount)
        assertEquals(today, planting.plantedDate)
        assertEquals(Message(Res.string.message_crop_added, listOf("Bean")), awaitState { it.message != null }.message)
        assertNull(awaitState { !it.isTrayOpen }.newPlanting)
    }

    @Test
    fun `tapping a planting selects it and tapping near one picks the nearest`() = runTest {
        val id = plant(2, 1, "Kale")

        tap(middleOf(2, 1))
        assertEquals(id, awaitState { it.selected != null }.selectedId)

        viewModel.selection.deselect()
        awaitState { it.selected == null }
        // Just outside its area, but inside a 2 foot target around it.
        tap(BedPoint(1 * 96 + 96 + 20, 2 * 96 + 48), target = 2 * 96)
        assertEquals(id, awaitState { it.selected != null }.selectedId)
    }

    @Test
    fun `tapping open ground with no room for a planting does nothing`() = runTest {
        // Everything but a 1 inch strip down the right edge, which is under the 2 inch minimum.
        val id = repo.plant(
            bedId = bedId,
            area = BedArea(0, 0, 4 * 96 - 8, 8 * 96),
            cropName = "Kale",
            variety = null,
            sowing = Sowing.Planted,
            plantCount = 1,
            plantedDate = today,
            seedPacketId = null,
            today = today,
        )
        awaitState { it.plantingById(id) != null }

        tap(BedPoint(4 * 96 - 4, 100))

        assertFalse(viewModel.uiState.value.isTrayOpen)
    }

    @Test
    fun `the first open foot is offered for screen readers`() = runTest {
        plant(0, 0, "Kale")

        viewModel.selection.addFirstOpen(bedId)

        assertEquals(BedArea.foot(0, 1), awaitState { it.newPlanting != null }.newPlanting?.area)
    }

    @Test
    fun `tapping while a sheet is open changes nothing`() = runTest {
        tapGround(0, 0)
        awaitForm()

        tap(middleOf(3, 3))

        assertEquals(BedArea.foot(0, 0), awaitForm().area)
    }

    @Test
    fun `while plantings are shown a tap selects one and never adds`() = runTest {
        val id = plant(0, 0, "Kale")
        viewModel.editBed(bedId)
        viewModel.removeBed()
        viewModel.showPlantings()
        awaitState { it.highlightedBed != null }

        tap(middleOf(3, 3))
        assertNull(viewModel.uiState.value.newPlanting)
        tap(middleOf(0, 0))

        val state = awaitState { it.selected != null }
        assertEquals(id, state.selectedId)
        assertEquals(bedId, state.highlightedBed?.id)
        viewModel.selection.deselect()
        assertEquals(bedId, awaitState { it.selected == null }.highlightedBed?.id)
    }

    @Test
    fun `details open for the selected planting`() = runTest {
        val id = plant(2, 1, "Kale")

        showDetailsOf(id)

        assertEquals(PlantingOverlay.Details(id), viewModel.uiState.value.plantingOverlay)
    }

    @Test
    fun `clearing a planting says where the crop went`() = runTest {
        val id = plant(0, 0, "Garlic")
        viewModel.selection.select(id)
        viewModel.selection.startClearing()
        awaitState { it.plantingOverlay is PlantingOverlay.Clear }

        viewModel.editor.confirmClear()

        val message = awaitState { it.message != null }.message
        assertEquals(Res.string.message_crop_cleared, message?.textRes)
        assertEquals(listOf("Garlic"), message?.args)
        assertNotNull(message?.undo)
        assertNull(awaitState { it.plantings.isEmpty() && it.selected == null }.selected)
    }

    @Test
    fun `notes typed in the clear sheet are kept when clearing is canceled`() = runTest {
        val id = plant(0, 0, "Garlic")
        viewModel.selection.select(id)
        viewModel.selection.startClearing()
        viewModel.editor.updateClearNotes("Small bulbs")

        viewModel.editor.cancelClearing()

        // The saved notes and the sheet reach the state separately, so wait for both.
        awaitState { it.plantingById(id)?.notes == "Small bulbs" && it.plantingOverlay == PlantingOverlay.Details(id) }
    }

    @Test
    fun `leaving the notes field saves them and leaves the sheet open`() = runTest {
        val id = plant(0, 0, "Garlic")
        viewModel.selection.select(id)
        viewModel.selection.startClearing()
        viewModel.editor.updateClearNotes("Small bulbs")

        viewModel.editor.saveClearNotes()

        val state = awaitState { it.plantingById(id)?.notes == "Small bulbs" }
        assertIs<PlantingOverlay.Clear>(state.plantingOverlay)
    }

    @Test
    fun `editing a planting saves the change and returns to its details`() = runTest {
        val id = plant(2, 1, "Kale")
        showDetailsOf(id)
        viewModel.editor.startEditing()
        assertEquals("Kale", awaitForm().cropName)

        viewModel.editor.updateVariety("Lacinato")
        viewModel.editor.save()

        awaitState { it.plantingById(id)?.variety == "Lacinato" }
        assertEquals(
            PlantingOverlay.Details(id),
            awaitState {
                it.plantingOverlay is PlantingOverlay.Details
            }.plantingOverlay,
        )
    }

    @Test
    fun `clearing a planting keeps its history with the chosen removal date`() = runTest {
        val id = plant(3, 3, "Lettuce", plantedDate = today.minusDays(50))
        viewModel.selection.select(id)
        viewModel.selection.startClearing()
        val clear =
            assertIs<PlantingOverlay.Clear>(awaitState { it.plantingOverlay is PlantingOverlay.Clear }.plantingOverlay)
        assertEquals(today, clear.removedDate)

        viewModel.editor.updateRemovedDate(today.minusDays(2))
        viewModel.editor.confirmClear()

        awaitState { it.plantings.isEmpty() && it.plantingOverlay == PlantingOverlay.None }
        assertEquals(today.minusDays(2), repo.historyAt(bedId, 3, 3).single().removedDate)
    }

    @Test
    fun `a removal date after today is held at today`() = runTest {
        val id = plant(3, 3, "Lettuce", plantedDate = today.minusDays(50))
        viewModel.selection.select(id)
        viewModel.selection.startClearing()
        awaitState { it.plantingOverlay is PlantingOverlay.Clear }
        viewModel.editor.updateRemovedDate(today.minusDays(2))
        awaitState { (it.plantingOverlay as? PlantingOverlay.Clear)?.removedDate == today.minusDays(2) }

        viewModel.editor.updateRemovedDate(today.plusDays(5))

        awaitState { (it.plantingOverlay as? PlantingOverlay.Clear)?.removedDate == today }
    }

    @Test
    fun `confirming a canceled plan after it was marked planted fails instead of clearing it`() = runTest {
        var now = today
        val movingClock = { now }
        viewModel =
            YardViewModel(
                repo,
                SeedRepository(db, repo.crops, movingClock),
                ReminderRepository(db),
                movingClock,
                AnimationSettings(preferences),
                testTiming(db),
            )
        viewModels.put("yard", viewModel)
        val id = plant(7, 0, "Peas", plantedDate = today.plusDays(1))
        viewModel.selection.select(id)
        viewModel.selection.startClearing()
        awaitState { it.plantingOverlay is PlantingOverlay.Clear }

        now = now.plusDays(1)
        viewModel.refreshToday()
        markPlanted(id, today.plusDays(1))
        viewModel.editor.confirmClear()

        val state = awaitState { (it.plantingOverlay as? PlantingOverlay.Clear)?.errorRes != null }
        assertEquals(Res.string.error_cancel_plan_failed, (state.plantingOverlay as PlantingOverlay.Clear).errorRes)
        assertNull(repo.historyAt(bedId, 7, 0).single().removedDate)
    }

    @Test
    fun `the clear sheet starts with the notes so far and saves the edited notes`() = runTest {
        val id = repo.plantFoot(bedId, 3, 3, "Lettuce", plantedDate = today.minusDays(50), notes = "Bolted early")
        awaitState { it.plantingById(id) != null }
        viewModel.selection.select(id)
        viewModel.selection.startClearing()
        val clear =
            assertIs<PlantingOverlay.Clear>(awaitState { it.plantingOverlay is PlantingOverlay.Clear }.plantingOverlay)
        assertEquals("Bolted early", clear.notes)

        viewModel.editor.updateClearNotes("Bolted early. Plant in fall.")
        viewModel.editor.confirmClear()

        awaitState { it.plantingOverlay == PlantingOverlay.None }
        assertEquals("Bolted early. Plant in fall.", repo.historyAt(bedId, 3, 3).single().notes)
    }

    @Test
    fun `notes typed into the clear sheet stop at the limit`() = runTest {
        val id = plant(3, 3, "Lettuce", plantedDate = today.minusDays(50))
        viewModel.selection.select(id)
        viewModel.selection.startClearing()
        awaitState { it.plantingOverlay is PlantingOverlay.Clear }

        viewModel.editor.updateClearNotes("a".repeat(5_001))

        val state = awaitState { (it.plantingOverlay as? PlantingOverlay.Clear)?.notes?.length == 5_000 }
        assertEquals(5_000, (state.plantingOverlay as PlantingOverlay.Clear).notes.length)
    }

    @Test
    fun `the notes card opens the notes editor for that planting`() = runTest {
        val id = plant(3, 3, "Lettuce")
        showDetailsOf(id)

        viewModel.editor.startEditingNotes()

        assertEquals(
            PlantingOverlay.Notes(id),
            awaitState {
                it.plantingOverlay is PlantingOverlay.Notes
            }.plantingOverlay,
        )
    }

    @Test
    fun `clearing a planned planting starts at its planned date`() = runTest {
        val planned = today.plusDays(70)
        val id = plant(7, 0, "Peas", plantedDate = planned)
        viewModel.selection.select(id)

        viewModel.selection.startClearing()

        val clear =
            assertIs<PlantingOverlay.Clear>(awaitState { it.plantingOverlay is PlantingOverlay.Clear }.plantingOverlay)
        assertEquals(planned, clear.removedDate)
        assertTrue(clear.isCancelingPlan)
    }

    @Test
    fun `the form suggests crops and varieties used before`() = runTest {
        repo.plantFoot(bedId, 0, 0, "Tomato", "Sungold", plantedDate = today)
        repo.plantFoot(bedId, 0, 1, "Tomato", "Cherokee Purple", plantedDate = today)
        repo.plantFoot(bedId, 0, 2, "Turnip", plantedDate = today)
        awaitState { it.plantings[bedId]?.size == 3 }
        tapGround(5, 3)

        viewModel.editor.updateCropName("to")
        // Waits for exactly the expected chips, since the empty field first suggests every crop.
        awaitForm { it.cropName == "to" && it.cropSuggestions.map { crop -> crop.name } == listOf("Tomato") }

        viewModel.editor.updateCropName("Tomato")
        val form = awaitForm { it.varietySuggestions.isNotEmpty() }
        assertEquals(emptyList(), form.cropSuggestions)
        assertEquals(listOf("Cherokee Purple", "Sungold"), form.varietySuggestions)
    }

    @Test
    fun `planting an area that filled up meanwhile shows an error`() = runTest {
        tapGround(4, 0)
        awaitForm()
        repo.plantFoot(bedId, 4, 0, "Carrot", plantedDate = today)
        viewModel.editor.updateCropName("Onion")
        viewModel.editor.updateSowing(Sowing.Planted)

        viewModel.editor.save()

        val form = awaitForm { it.errorRes != null }
        assertEquals(Res.string.error_areas_overlap, form.errorRes)
        assertTrue(form.canSave)
    }

    @Test
    fun `dismissing the note clears it`() = runTest {
        awaitState { it.bedById(bedId) != null }
        tapGround(0, 0)
        awaitForm()
        viewModel.editor.updateCropName("Bean")
        viewModel.editor.updateSowing(Sowing.Planted)
        viewModel.editor.save()
        awaitState { it.message != null }

        viewModel.dismissMessage()

        assertNull(awaitState { it.message == null }.message)
    }

    private suspend fun awaitSavedArea(plantingId: Long, area: BedArea) {
        repo.observeYardPlantings().first { list -> list.firstOrNull { it.id == plantingId }?.area == area }
        // The map holds a pending area on screen and the test clock can end that early, so wait for the screen too.
        awaitState { it.plantingById(plantingId)?.area == area }
    }

    @Test
    fun `resizing a planting saves its new area and keeps the rest`() = runTest {
        val id = plant(0, 0, "Kale")
        val before = requireNotNull(repo.getPlanting(id))

        viewModel.mover.resize(id, BedArea(0, 0, 192, 96))

        awaitSavedArea(id, BedArea(0, 0, 192, 96))
        assertEquals(before.copy(area = BedArea(0, 0, 192, 96)), repo.getPlanting(id))
    }

    @Test
    fun `a resized planting shows its new size before the save lands`() = runTest {
        val id = plant(0, 0, "Kale")

        val release = holdDatabaseWrites()
        try {
            viewModel.mover.resize(id, BedArea(0, 0, 192, 96))
            awaitState { it.plantingById(id)?.area == BedArea(0, 0, 192, 96) }
        } finally {
            release.countDown()
        }
    }

    @Test
    fun `a resize onto another planting snaps back with a message`() = runTest {
        val id = plant(0, 0, "Kale")
        plant(0, 1, "Bean")

        viewModel.mover.resize(id, BedArea(0, 0, 144, 96))

        val state = awaitState { it.message != null && it.plantingById(id)?.area == BedArea.foot(0, 0) }
        assertEquals(Message(Res.string.message_areas_overlap), state.message)
    }

    @Test
    fun `a resize the data refuses says so by crop`() = runTest {
        val id = plant(0, 0, "Kale")

        viewModel.mover.resize(id, BedArea(0, 0, 4 * 96 + 96, 96))

        val state = awaitState { it.message != null }
        assertEquals(Message(Res.string.error_resize_failed, listOf("Kale")), state.message)
    }

    @Test
    fun `a move into another bed shows there at once and saves`() = runTest {
        val other = repo.addBed("Bed 2", rowCount = 3, columnCount = 3, BedPlacement(6, 0))
        val id = plant(0, 0, "Kale")
        awaitState { it.bedById(other) != null }

        // The save can't finish while writes are held, so only the move itself can show the planting in its new bed.
        // Waited for, not read at once: a database emission on another thread may still be building the state.
        val release = holdDatabaseWrites()
        try {
            viewModel.mover.move(id, other, BedArea.foot(1, 1))
            awaitState { it.plantingById(id)?.bedId == other }
        } finally {
            release.countDown()
        }

        repo.observeYardPlantings().first { list -> list.any { it.id == id && it.bedId == other } }
        awaitState { it.plantingById(id)?.bedId == other }
    }

    @Test
    fun `a move onto another planting goes back with a message`() = runTest {
        val id = plant(0, 0, "Kale")
        plant(0, 1, "Bean")

        viewModel.mover.move(id, bedId, BedArea.foot(0, 1))

        val state = awaitState { it.message != null && it.plantingById(id)?.area == BedArea.foot(0, 0) }
        assertEquals(Message(Res.string.message_areas_overlap), state.message)
    }

    @Test
    fun `a move the data refuses says so by crop`() = runTest {
        val id = plant(0, 0, "Kale")

        viewModel.mover.move(id, bedId, BedArea.foot(0, 9))

        val state = awaitState { it.message != null }
        assertEquals(Message(Res.string.error_move_failed, listOf("Kale")), state.message)
    }

    @Test
    fun `a screen reader moves the selected planting to another bed`() = runTest {
        val other = repo.addBed("Bed 2", rowCount = 3, columnCount = 3, BedPlacement(6, 0))
        val id = plant(2, 2, "Kale")
        awaitState { it.bedById(other) != null }
        viewModel.selection.select(id)
        awaitState { it.selected?.id == id }

        viewModel.selection.moveToBed(other)

        awaitState { it.plantingById(id)?.bedId == other && it.plantingById(id)?.area == BedArea.foot(0, 0) }
    }

    @Test
    fun `a lifted new planting moves to the bed it was dropped in`() = runTest {
        val other = repo.addBed("Bed 2", rowCount = 3, columnCount = 3, BedPlacement(6, 0))
        awaitState { it.bedById(other) != null }
        tap(middleOf(1, 1))
        awaitState { it.newPlanting != null }

        viewModel.selection.moveNew(other, BedArea.foot(2, 2))

        val state = awaitState { it.newPlanting?.bedId == other }
        assertEquals(BedArea.foot(2, 2), state.newPlanting?.area)
    }

    @Test
    fun `a screen reader resizes the selected planting an inch`() = runTest {
        val id = plant(1, 1, "Kale")
        viewModel.selection.select(id)
        awaitState { it.selected?.id == id }

        viewModel.selection.nudge(PlantingNudge.Wider)
        awaitSavedArea(id, BedArea(96, 96, 104, 96))
        viewModel.selection.nudge(PlantingNudge.Longer)

        awaitSavedArea(id, BedArea(96, 96, 104, 104))
    }

    @Test
    fun `nudging with nothing selected does nothing`() = runTest {
        val id = plant(1, 1, "Kale")

        viewModel.selection.nudge(PlantingNudge.Wider)

        assertEquals(BedArea.foot(1, 1), repo.getPlanting(id)?.area)
    }

    @Test
    fun `notes typed in the form are saved with a new planting`() = runTest {
        awaitState { it.bedById(bedId) != null }
        tapGround(0, 0)
        awaitForm()
        viewModel.editor.updateCropName("Bean")
        viewModel.editor.updateSowing(Sowing.Sown)

        viewModel.editor.updateFormNotes("Second sowing, inoculated")
        viewModel.editor.save()

        val state = awaitState { it.plantingOverlay == PlantingOverlay.None && it.plantings.isNotEmpty() }
        assertEquals("Second sowing, inoculated", state.plantings.getValue(bedId).single().notes)
    }

    @Test
    fun `the form for an existing planting starts with its notes and saves changes to them`() = runTest {
        val id = plant(2, 1, "Kale")
        repo.updateNotes(id, "Bolted early")
        awaitState { it.plantingById(id)?.notes == "Bolted early" }
        showDetailsOf(id)
        viewModel.editor.startEditing()
        assertEquals("Bolted early", awaitForm().notes)

        viewModel.editor.updateFormNotes("Bolted early. Pull in July.")
        viewModel.editor.save()

        awaitState { it.plantingById(id)?.notes == "Bolted early. Pull in July." }
    }

    @Test
    fun `emptying the notes in the form clears them`() = runTest {
        val id = plant(2, 1, "Kale")
        repo.updateNotes(id, "Bolted early")
        awaitState { it.plantingById(id)?.notes == "Bolted early" }
        showDetailsOf(id)
        viewModel.editor.startEditing()
        awaitForm()

        viewModel.editor.updateFormNotes("")
        viewModel.editor.save()

        awaitState { it.plantingOverlay is PlantingOverlay.Details && it.plantingById(id)?.notes == null }
    }

    @Test
    fun `notes in the form stop at the limit`() = runTest {
        awaitState { it.bedById(bedId) != null }
        tapGround(0, 0)
        awaitForm()

        viewModel.editor.updateFormNotes("a".repeat(GardenRepository.MAX_NOTES_LENGTH + 50))

        assertEquals(GardenRepository.MAX_NOTES_LENGTH, awaitForm().notes.length)
    }
}
