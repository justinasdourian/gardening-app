package com.gardeningapp.ui.bed

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.R
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.BedPoint
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.historyAt
import com.gardeningapp.data.plantFoot
import com.gardeningapp.ui.planting.PlantingForm
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.yard.YardMessage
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
class BedViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()

    private val today = LocalDate.of(2026, 12, 5)
    private val clock = Clock.fixed(today.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)

    private lateinit var repo: GardenRepository
    private lateinit var viewModel: BedViewModel
    private var bedId = 0L

    @Before
    fun createViewModel() = runTest {
        repo = GardenRepository(db, preferences)
        bedId = repo.addBed("Bed 1", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
        viewModel = BedViewModel(bedId, repo, SeedRepository(db, repo.crops, clock), clock)
        viewModels.put("bed", viewModel)
    }

    @After
    fun clearViewModels() = viewModels.clear()

    private suspend fun awaitState(predicate: (BedUiState) -> Boolean): BedUiState = viewModel.uiState.first(predicate)

    private suspend fun awaitForm(predicate: (PlantingForm) -> Boolean = { true }): PlantingForm {
        val state = awaitState { state -> state.formOrNull()?.let(predicate) == true }
        return requireNotNull(state.formOrNull())
    }

    private fun BedUiState.formOrNull(): PlantingForm? = (overlay as? PlantingOverlay.Form)?.form

    /** The middle of the whole foot at [row] and [column], in bed units. */
    private fun middleOf(row: Int, column: Int) = BedPoint(column * 96 + 48, row * 96 + 48)

    private fun tapGround(row: Int, column: Int) = viewModel.tap(middleOf(row, column), reach = 0, target = 0)

    private suspend fun plant(row: Int, column: Int, crop: String, plantedDate: LocalDate = today.minusDays(10)): Long {
        val id = repo.plantFoot(bedId, row, column, crop, plantedDate = plantedDate)
        awaitState { state -> state.plantingById(id) != null }
        return id
    }

    private suspend fun showDetailsOf(id: Long) {
        viewModel.select(id)
        viewModel.showDetails()
        awaitState { it.overlay is PlantingOverlay.Details }
    }

    @Test
    fun `the close-up loads its bed and plantings`() = runTest {
        plant(0, 0, "Garlic")

        val state = awaitState { it.isLoaded && it.plantings.isNotEmpty() }

        assertEquals("Bed 1", state.bed?.name)
        assertEquals(listOf("Garlic"), state.plantings.map { it.cropName })
    }

    @Test
    fun `tapping open ground opens a form for a one foot planting dated today`() = runTest {
        awaitState { it.bed != null }

        viewModel.tap(BedPoint(150, 250), reach = 0, target = 0)

        val form = awaitForm()
        assertEquals(BedArea(102, 202, 96, 96), form.area)
        assertEquals(bedId, form.bedId)
        assertNull(form.editingPlantingId)
        assertEquals(today, form.plantedDate)
        assertFalse(form.canSave)
    }

    @Test
    fun `a new planting's area shows as an outline until the form closes`() = runTest {
        awaitState { it.bed != null }

        tapGround(1, 1)

        assertEquals(BedArea.foot(1, 1), awaitState { it.draftArea != null }.draftArea)
        viewModel.cancelForm()
        assertNull(awaitState { it.overlay == PlantingOverlay.None }.draftArea)
    }

    @Test
    fun `canceling the form drops the new area and plants nothing`() = runTest {
        awaitState { it.bed != null }
        tapGround(1, 1)
        awaitForm()

        viewModel.cancelForm()

        awaitState { it.overlay == PlantingOverlay.None }
        assertEquals(emptyList(), viewModel.uiState.value.plantings)
    }

    @Test
    fun `saving the form plants the area, says so and closes the sheet`() = runTest {
        awaitState { it.bed != null }
        tapGround(0, 0)
        awaitForm()
        viewModel.updateCropName("Bean")
        viewModel.updateVariety("Provider")
        viewModel.updateSowing(Sowing.Planted)
        viewModel.updatePlantCount(9)

        viewModel.save()

        val state = awaitState { it.overlay == PlantingOverlay.None && it.plantings.isNotEmpty() }
        val planting = state.plantings.single()
        assertEquals(BedArea.foot(0, 0), planting.area)
        assertEquals("Bean", planting.cropName)
        assertEquals("Provider", planting.variety)
        assertEquals(9, planting.plantCount)
        assertEquals(today, planting.plantedDate)
        assertEquals(YardMessage(R.string.message_crop_added, "Bean"), awaitState { it.message != null }.message)
    }

    @Test
    fun `tapping a planting selects it and tapping near one picks the nearest`() = runTest {
        val id = plant(2, 1, "Kale")

        viewModel.tap(middleOf(2, 1), reach = 0, target = 0)
        assertEquals(id, awaitState { it.selectedId != null }.selected?.id)

        viewModel.deselect()
        awaitState { it.selectedId == null }
        // Just outside its area, but inside a 2 foot target around it.
        viewModel.tap(BedPoint(1 * 96 + 96 + 20, 2 * 96 + 48), reach = 0, target = 2 * 96)
        assertEquals(id, awaitState { it.selectedId != null }.selectedId)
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
        )
        awaitState { it.plantingById(id) != null }

        viewModel.tap(BedPoint(4 * 96 - 4, 100), reach = 0, target = 0)

        assertEquals(PlantingOverlay.None, viewModel.uiState.value.overlay)
        assertNull(viewModel.uiState.value.selectedId)
    }

    @Test
    fun `the first open foot is offered for screen readers`() = runTest {
        plant(0, 0, "Kale")

        viewModel.addFirstOpenPlanting()

        assertEquals(BedArea.foot(0, 1), awaitForm().area)
    }

    @Test
    fun `tapping while a sheet is open changes nothing`() = runTest {
        awaitState { it.bed != null }
        tapGround(0, 0)
        awaitForm()

        tapGround(3, 3)

        assertEquals(BedArea.foot(0, 0), awaitForm().area)
    }

    @Test
    fun `details open for the selected planting`() = runTest {
        val id = plant(2, 1, "Kale")

        showDetailsOf(id)

        assertEquals(PlantingOverlay.Details(id), viewModel.uiState.value.overlay)
    }

    @Test
    fun `clearing a planting says where the crop went`() = runTest {
        val id = plant(0, 0, "Garlic")
        viewModel.select(id)
        viewModel.startClearingSelected()
        awaitState { it.overlay is PlantingOverlay.Clear }

        viewModel.confirmClear()

        val message = awaitState { it.message != null }.message
        assertEquals(YardMessage(R.string.message_crop_cleared, "Garlic"), message)
        assertNull(awaitState { it.plantings.isEmpty() }.selected)
    }

    @Test
    fun `notes typed in the clear sheet are kept when clearing is canceled`() = runTest {
        val id = plant(0, 0, "Garlic")
        viewModel.select(id)
        viewModel.startClearingSelected()
        viewModel.updateClearNotes("Small bulbs")

        viewModel.cancelClearing()

        val state = awaitState { it.plantingById(id)?.notes == "Small bulbs" }
        assertEquals(PlantingOverlay.Details(id), state.overlay)
    }

    @Test
    fun `leaving the notes field saves them and leaves the sheet open`() = runTest {
        val id = plant(0, 0, "Garlic")
        viewModel.select(id)
        viewModel.startClearingSelected()
        viewModel.updateClearNotes("Small bulbs")

        viewModel.saveClearNotes()

        val state = awaitState { it.plantingById(id)?.notes == "Small bulbs" }
        assertIs<PlantingOverlay.Clear>(state.overlay)
    }

    @Test
    fun `editing a planting saves the change and returns to its details`() = runTest {
        val id = plant(2, 1, "Kale")
        showDetailsOf(id)
        viewModel.startEditing()
        assertEquals("Kale", awaitForm().cropName)

        viewModel.updateVariety("Lacinato")
        viewModel.save()

        awaitState { it.plantingById(id)?.variety == "Lacinato" }
        assertEquals(PlantingOverlay.Details(id), awaitState { it.overlay is PlantingOverlay.Details }.overlay)
    }

    @Test
    fun `clearing a planting keeps its history with the chosen removal date`() = runTest {
        val id = plant(3, 3, "Lettuce", plantedDate = today.minusDays(50))
        viewModel.select(id)
        viewModel.startClearingSelected()
        val clear = assertIs<PlantingOverlay.Clear>(awaitState { it.overlay is PlantingOverlay.Clear }.overlay)
        assertEquals(today, clear.removedDate)

        viewModel.updateRemovedDate(today.minusDays(2))
        viewModel.confirmClear()

        awaitState { it.plantings.isEmpty() && it.overlay == PlantingOverlay.None }
        assertEquals(today.minusDays(2), repo.historyAt(bedId, 3, 3).single().removedDate)
    }

    @Test
    fun `a removal date after today is held at today`() = runTest {
        val id = plant(3, 3, "Lettuce", plantedDate = today.minusDays(50))
        viewModel.select(id)
        viewModel.startClearingSelected()
        awaitState { it.overlay is PlantingOverlay.Clear }
        viewModel.updateRemovedDate(today.minusDays(2))
        awaitState { (it.overlay as? PlantingOverlay.Clear)?.removedDate == today.minusDays(2) }

        viewModel.updateRemovedDate(today.plusDays(5))

        awaitState { (it.overlay as? PlantingOverlay.Clear)?.removedDate == today }
    }

    @Test
    fun `confirming a canceled plan after it went in fails instead of clearing it`() = runTest {
        var now = today.atStartOfDay(ZoneOffset.UTC).toInstant()
        val movingClock = object : Clock() {
            override fun getZone() = ZoneOffset.UTC

            override fun withZone(zone: java.time.ZoneId) = this

            override fun instant(): Instant = now
        }
        viewModel = BedViewModel(bedId, repo, SeedRepository(db, repo.crops, movingClock), movingClock)
        viewModels.put("bed", viewModel)
        val id = plant(7, 0, "Peas", plantedDate = today.plusDays(1))
        viewModel.select(id)
        viewModel.startClearingSelected()
        awaitState { it.overlay is PlantingOverlay.Clear }

        now = now.plusSeconds(24 * 60 * 60)
        viewModel.refreshToday()
        viewModel.confirmClear()

        val state = awaitState { (it.overlay as? PlantingOverlay.Clear)?.errorRes != null }
        assertEquals(R.string.error_clear_failed, (state.overlay as PlantingOverlay.Clear).errorRes)
        assertNull(repo.historyAt(bedId, 7, 0).single().removedDate)
    }

    @Test
    fun `the clear sheet starts with the notes so far and saves the edited notes`() = runTest {
        val id = repo.plantFoot(bedId, 3, 3, "Lettuce", plantedDate = today.minusDays(50), notes = "Bolted early")
        awaitState { it.plantingById(id) != null }
        viewModel.select(id)
        viewModel.startClearingSelected()
        val clear = assertIs<PlantingOverlay.Clear>(awaitState { it.overlay is PlantingOverlay.Clear }.overlay)
        assertEquals("Bolted early", clear.notes)

        viewModel.updateClearNotes("Bolted early. Plant in fall.")
        viewModel.confirmClear()

        awaitState { it.overlay == PlantingOverlay.None }
        assertEquals("Bolted early. Plant in fall.", repo.historyAt(bedId, 3, 3).single().notes)
    }

    @Test
    fun `notes typed into the clear sheet stop at the limit`() = runTest {
        val id = plant(3, 3, "Lettuce", plantedDate = today.minusDays(50))
        viewModel.select(id)
        viewModel.startClearingSelected()
        awaitState { it.overlay is PlantingOverlay.Clear }

        viewModel.updateClearNotes("a".repeat(5_001))

        val state = awaitState { (it.overlay as? PlantingOverlay.Clear)?.notes?.length == 5_000 }
        assertEquals(5_000, (state.overlay as PlantingOverlay.Clear).notes.length)
    }

    @Test
    fun `the notes card opens the notes editor for that planting`() = runTest {
        val id = plant(3, 3, "Lettuce")
        showDetailsOf(id)

        viewModel.startEditingNotes()

        assertEquals(PlantingOverlay.Notes(id), awaitState { it.overlay is PlantingOverlay.Notes }.overlay)
    }

    @Test
    fun `clearing a planned planting starts at its planned date`() = runTest {
        val planned = today.plusDays(70)
        val id = plant(7, 0, "Peas", plantedDate = planned)
        viewModel.select(id)

        viewModel.startClearingSelected()

        val clear = assertIs<PlantingOverlay.Clear>(awaitState { it.overlay is PlantingOverlay.Clear }.overlay)
        assertEquals(planned, clear.removedDate)
        assertTrue(clear.isCancelingPlan)
    }

    @Test
    fun `the form suggests crops and varieties used before`() = runTest {
        repo.plantFoot(bedId, 0, 0, "Tomato", "Sungold", plantedDate = today)
        repo.plantFoot(bedId, 0, 1, "Tomato", "Cherokee Purple", plantedDate = today)
        repo.plantFoot(bedId, 0, 2, "Turnip", plantedDate = today)
        awaitState { it.plantings.size == 3 }
        tapGround(5, 3)

        viewModel.updateCropName("to")
        // Waits for exactly the expected chips, since the empty field first suggests every crop.
        awaitForm { it.cropName == "to" && it.cropSuggestions.map { crop -> crop.name } == listOf("Tomato") }

        viewModel.updateCropName("Tomato")
        val form = awaitForm { it.varietySuggestions.isNotEmpty() }
        assertEquals(emptyList(), form.cropSuggestions)
        assertEquals(listOf("Cherokee Purple", "Sungold"), form.varietySuggestions)
    }

    @Test
    fun `planting an area that filled up meanwhile shows an error`() = runTest {
        awaitState { it.bed != null }
        tapGround(4, 0)
        awaitForm()
        repo.plantFoot(bedId, 4, 0, "Carrot", plantedDate = today)
        viewModel.updateCropName("Onion")
        viewModel.updateSowing(Sowing.Planted)

        viewModel.save()

        val form = awaitForm { it.errorRes != null }
        assertEquals(R.string.error_areas_overlap, form.errorRes)
        assertTrue(form.canSave)
    }

    @Test
    fun `dismissing the note clears it`() = runTest {
        awaitState { it.bed != null }
        tapGround(0, 0)
        awaitForm()
        viewModel.updateCropName("Bean")
        viewModel.updateSowing(Sowing.Planted)
        viewModel.save()
        awaitState { it.message != null }

        viewModel.dismissMessage()

        assertNull(awaitState { it.message == null }.message)
    }

    @Test
    fun `a removed bed leaves the close-up with no bed`() = runTest {
        awaitState { it.bed != null }

        repo.removeBed(bedId, today)

        assertNull(awaitState { it.bed == null }.bed)
    }

    private suspend fun awaitSavedArea(plantingId: Long, area: BedArea) {
        repo.observeActivePlantings(bedId).first { list -> list.firstOrNull { it.id == plantingId }?.area == area }
        // The close-up holds a pending area on screen and the test clock can end that early, so wait for the screen too.
        awaitState { it.plantingById(plantingId)?.area == area }
    }

    @Test
    fun `drawing a rectangle opens the form for that size`() = runTest {
        awaitState { it.bed != null }

        viewModel.drawn(BedArea(10, 20, 200, 100))

        assertEquals(BedArea(10, 20, 200, 100), awaitForm().area)
    }

    @Test
    fun `moving a planting saves its new area and keeps the rest`() = runTest {
        val id = plant(0, 0, "Kale")
        val before = requireNotNull(repo.getPlanting(id))

        viewModel.changeArea(id, BedArea.foot(2, 1), isResize = false)

        awaitSavedArea(id, BedArea.foot(2, 1))
        assertEquals(before.copy(area = BedArea.foot(2, 1)), repo.getPlanting(id))
    }

    @Test
    fun `a moved planting shows where it is going before the save lands`() = runTest {
        val id = plant(0, 0, "Kale")

        viewModel.changeArea(id, BedArea.foot(2, 1), isResize = false)

        assertEquals(BedArea.foot(2, 1), viewModel.uiState.value.plantingById(id)?.area)
    }

    @Test
    fun `a move onto another planting snaps back with a message`() = runTest {
        val id = plant(0, 0, "Kale")
        plant(0, 1, "Bean")

        viewModel.changeArea(id, BedArea(48, 0, 96, 96), isResize = false)

        val state = awaitState { it.message != null && it.plantingById(id)?.area == BedArea.foot(0, 0) }
        assertEquals(YardMessage(R.string.error_areas_overlap), state.message)
    }

    @Test
    fun `a move the data refuses says so by crop`() = runTest {
        val id = plant(0, 0, "Kale")

        viewModel.changeArea(id, BedArea(0, 0, 4 * 96 + 96, 96), isResize = false)

        val state = awaitState { it.message != null && it.plantingById(id)?.area == BedArea.foot(0, 0) }
        assertEquals(YardMessage(R.string.error_move_failed, "Kale"), state.message)
    }

    @Test
    fun `a resize the data refuses says so by crop`() = runTest {
        val id = plant(0, 0, "Kale")

        viewModel.changeArea(id, BedArea(0, 0, 4 * 96 + 96, 96), isResize = true)

        val state = awaitState { it.message != null }
        assertEquals(YardMessage(R.string.error_resize_failed, "Kale"), state.message)
    }

    @Test
    fun `a screen reader nudges the selected planting an inch`() = runTest {
        val id = plant(1, 1, "Kale")
        viewModel.select(id)
        awaitState { it.selectedId == id }

        viewModel.nudgeSelected(PlantingNudge.MoveRight)
        awaitSavedArea(id, BedArea(104, 96, 96, 96))
        viewModel.nudgeSelected(PlantingNudge.Longer)

        awaitSavedArea(id, BedArea(104, 96, 96, 104))
    }

    @Test
    fun `nudging with nothing selected does nothing`() = runTest {
        val id = plant(1, 1, "Kale")

        viewModel.nudgeSelected(PlantingNudge.MoveRight)

        assertEquals(BedArea.foot(1, 1), repo.getPlanting(id)?.area)
    }

    @Test
    fun `notes typed in the form are saved with a new planting`() = runTest {
        awaitState { it.bed != null }
        tapGround(0, 0)
        awaitForm()
        viewModel.updateCropName("Bean")
        viewModel.updateSowing(Sowing.Sown)

        viewModel.updateFormNotes("Second sowing, inoculated")
        viewModel.save()

        val state = awaitState { it.overlay == PlantingOverlay.None && it.plantings.isNotEmpty() }
        assertEquals("Second sowing, inoculated", state.plantings.single().notes)
    }

    @Test
    fun `the form for an existing planting starts with its notes and saves changes to them`() = runTest {
        val id = plant(2, 1, "Kale")
        repo.updateNotes(id, "Bolted early")
        awaitState { it.plantingById(id)?.notes == "Bolted early" }
        showDetailsOf(id)
        viewModel.startEditing()
        assertEquals("Bolted early", awaitForm().notes)

        viewModel.updateFormNotes("Bolted early. Pull in July.")
        viewModel.save()

        awaitState { it.plantingById(id)?.notes == "Bolted early. Pull in July." }
    }

    @Test
    fun `emptying the notes in the form clears them`() = runTest {
        val id = plant(2, 1, "Kale")
        repo.updateNotes(id, "Bolted early")
        awaitState { it.plantingById(id)?.notes == "Bolted early" }
        showDetailsOf(id)
        viewModel.startEditing()
        awaitForm()

        viewModel.updateFormNotes("")
        viewModel.save()

        awaitState { it.overlay is PlantingOverlay.Details && it.plantingById(id)?.notes == null }
    }

    @Test
    fun `notes in the form stop at the limit`() = runTest {
        awaitState { it.bed != null }
        tapGround(0, 0)
        awaitForm()

        viewModel.updateFormNotes("a".repeat(GardenRepository.MAX_NOTES_LENGTH + 50))

        assertEquals(GardenRepository.MAX_NOTES_LENGTH, awaitForm().notes.length)
    }
}
