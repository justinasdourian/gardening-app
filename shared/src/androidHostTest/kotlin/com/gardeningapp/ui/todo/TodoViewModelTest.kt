package com.gardeningapp.ui.todo

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.CelebratedCrop
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_message_cleared
import com.gardeningapp.shared.resources.reminder_message_harvest_deleted
import com.gardeningapp.shared.resources.reminder_message_n_thinned
import com.gardeningapp.shared.resources.reminder_message_plan_canceled
import com.gardeningapp.testTiming
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.harvests.HarvestSheet
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.reminders.ReminderSheet
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class TodoViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()

    /** A Monday. */
    private val today = LocalDate(2026, 7, 6)
    private val clock = { today }

    private lateinit var repo: GardenRepository
    private lateinit var reminders: ReminderRepository
    private lateinit var viewModel: TodoViewModel
    private var bedId = 0L

    @Before
    fun createViewModel() = runTest {
        repo = GardenRepository(db, preferences)
        val seeds = SeedRepository(db, repo.crops, clock)
        reminders = ReminderRepository(db)
        bedId = repo.addBed("Bed 2", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
        viewModel =
            TodoViewModel(
                repo,
                seeds,
                reminders,
                clock,
                DayOfWeek.SUNDAY,
                AnimationSettings(preferences),
                testTiming(db),
            )
        viewModels.put("todo", viewModel)
        awaitState { it.isLoaded && it.bedById(bedId) != null }
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private suspend fun awaitState(predicate: (TodoUiState) -> Boolean) = viewModel.uiState.first(predicate)

    /** A sown crop, whose Thin falls 21 days after [planted]. */
    private suspend fun plant(planted: LocalDate, row: Int = 0, variety: String? = null): Planting {
        val id = repo.plant(
            bedId,
            BedArea.foot(row, 0),
            "Carrot",
            variety = variety,
            sowing = Sowing.Sown,
            plantCount = null,
            plantedDate = planted,
            seedPacketId = null,
            today = today,
        )
        val state = awaitState { it.plantingById(id) != null && it.reminderBook.of(id).isNotEmpty() }
        return requireNotNull(state.plantingById(id))
    }

    private fun thin(planting: Planting): Reminder =
        viewModel.uiState.value.reminderBook.of(planting.id).first { it.type == ReminderType.Thin }

    private fun lines(): List<TodoLine> = viewModel.uiState.value.sections.flatMap { it.lines }

    private suspend fun awaitMessage(predicate: (Message) -> Boolean): Message =
        requireNotNull(awaitState { state -> state.message?.let(predicate) == true }.message)

    @Test
    fun `a harvest logged from To do plays the basket`() = runTest {
        val carrot = plant(today.minusDays(60))

        viewModel.harvests.log(carrot.id)
        awaitState { it.harvestSheet is HarvestSheet.Open }
        viewModel.harvests.save()
        val animation = requireNotNull(awaitState { it.animation != null }.animation)

        assertEquals(listOf(CelebratedCrop("Carrot", null)), animation.celebration.crops)
    }

    @Test
    fun `To do names each garden until it is narrowed to one`() = runTest {
        val plot = repo.gardens.add("Plot")
        plant(today.minusDays(21))
        awaitState { it.gardens.size == 2 && lines().isNotEmpty() }
        assertEquals(listOf("My garden"), lines().single().entries.map { it.gardenName })

        viewModel.showGarden(plot)
        awaitState { it.filteredGarden?.name == "Plot" && it.sections.isEmpty() && it.undated.isEmpty() }

        viewModel.openedFromBar(1)
        awaitState { it.gardenFilter == null && it.sections.isNotEmpty() }
    }

    @Test
    fun `plantings without a harvest date are asked for one`() = runTest {
        plant(today)

        val state = awaitState { it.undated.isNotEmpty() }

        assertEquals("Carrot", state.undated.single().name)
    }

    @Test
    fun `marking a group done skips the unticked ones and Undo brings the rest back`() = runTest {
        val first = plant(today.minusDays(21))
        val second = plant(today.minusDays(21), row = 1)
        val third = plant(today.minusDays(21), row = 2)
        awaitState { lines().singleOrNull()?.plantingCount == 3 }
        viewModel.toggle(lines().single().key)
        viewModel.tick(thin(third).id)
        awaitState { it.unticked.isNotEmpty() }

        viewModel.finishGroup(lines().single())
        val message = awaitMessage { it.pluralsRes == Res.plurals.reminder_message_n_thinned }

        assertEquals(2, message.quantity)
        awaitState { thin(first).isFinished && thin(second).isFinished && !thin(third).isFinished }
        viewModel.undo(message)
        awaitState { !thin(first).isFinished && !thin(second).isFinished }
    }

    @Test
    fun `a late group asks which day, once for all of them`() = runTest {
        val first = plant(today.minusDays(23))
        val second = plant(today.minusDays(23), row = 1)
        awaitState { lines().singleOrNull()?.isGroup == true }

        viewModel.finishGroup(lines().single())
        val sheet = awaitState { it.reminderSheet is ReminderSheet.PickDay }.reminderSheet
        viewModel.reminders.pickDay(today.minusDays(1))

        assertEquals(2, assertIs<ReminderSheet.PickDay>(sheet).groupIds.size)
        awaitState {
            thin(first).lastDoneDate == today.minusDays(1) && thin(second).lastDoneDate == today.minusDays(1)
        }
    }

    @Test
    fun `Clear reminders empties Earlier, marks nothing done and has Undo`() = runTest {
        val late = plant(today.minusDays(23))
        awaitState { state -> state.sections.any { it.heading == TodoHeading.Earlier } }

        viewModel.reminders.clearEarlier()
        val message = awaitMessage { it.textRes == Res.string.reminder_message_cleared }
        awaitState { state -> state.sections.none { it.heading == TodoHeading.Earlier } }

        assertEquals(null, thin(late).lastDoneDate)
        viewModel.undo(message)
        awaitState { state -> state.sections.any { it.heading == TodoHeading.Earlier } }
    }

    @Test
    fun `editing from a line leaves out the button to finish it`() = runTest {
        val planting = plant(today.minusDays(20))

        viewModel.reminders.open(thin(planting).id, offersFinish = false)
        val sheet = awaitState { it.reminderSheet is ReminderSheet.Edit }.reminderSheet

        assertEquals(false, assertIs<ReminderSheet.Edit>(sheet).form.canFinish)
    }

    @Test
    fun `keeping a plan canceled from a line closes, rather than opening the planting`() = runTest {
        val plan = plant(today.plusDays(3))

        viewModel.cancelPlan(plan.id)
        awaitState { it.plantingOverlay is PlantingOverlay.Clear }
        viewModel.editor.cancelClearing()

        awaitState { it.plantingOverlay == PlantingOverlay.None }
    }

    @Test
    fun `canceling a plan from a line removes it, with Undo`() = runTest {
        val plan = plant(today.plusDays(3))

        viewModel.cancelPlan(plan.id)
        awaitState { it.plantingOverlay is PlantingOverlay.Clear }
        viewModel.editor.confirmClear()
        val message = awaitMessage { it.textRes == Res.string.reminder_message_plan_canceled }

        awaitState { it.plantingById(plan.id) == null && !it.hasPlantings }
        viewModel.undo(message)
        awaitState { it.plantingById(plan.id) != null }
    }

    @Test
    fun `deleting from a line asks first`() = runTest {
        val planting = plant(today.minusDays(20))
        val id = thin(planting).id

        viewModel.reminders.askDelete(id)
        awaitState { it.reminderSheet is ReminderSheet.ConfirmDelete }
        viewModel.reminders.confirmDelete()

        awaitState { state -> state.reminderBook.of(planting.id).none { it.id == id } }
    }

    @Test
    fun `deleting a harvest reminder says the date stays`() = runTest {
        val planting = plant(today.minusDays(20))
        val harvest = viewModel.uiState.value.reminderBook.of(planting.id).first { it.type == ReminderType.Harvest }

        viewModel.reminders.askDelete(harvest.id)
        awaitState { it.reminderSheet is ReminderSheet.ConfirmDelete }
        viewModel.reminders.confirmDelete()

        awaitMessage { it.textRes == Res.string.reminder_message_harvest_deleted }
    }

    @Test
    fun `the calendar lists the picked day and marks its month`() = runTest {
        plant(today.minusDays(20))
        awaitState { lines().isNotEmpty() }

        viewModel.show(TodoView.Calendar)
        viewModel.showDay(today.plusDays(1))
        val state = awaitState { it.view == TodoView.Calendar && it.day == today.plusDays(1) }

        assertEquals(listOf(ReminderType.Thin), state.dayLines.map { it.type })
        assertTrue(today.plusDays(1) in state.marks)
    }

    @Test
    fun `a calendar mark carries the variety, which picks its drawing`() = runTest {
        plant(today.minusDays(20), variety = "Nantes")
        awaitState { lines().isNotEmpty() }

        viewModel.show(TodoView.Calendar)
        val state = awaitState { it.view == TodoView.Calendar && today.plusDays(1) in it.marks }

        assertEquals("Nantes", state.marks.getValue(today.plusDays(1)).single().variety)
    }
}
