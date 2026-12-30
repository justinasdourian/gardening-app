package com.gardeningapp.ui.yard

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.LastTime
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.Planting
import com.gardeningapp.data.Reminder
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.message_crop_cleared
import com.gardeningapp.shared.resources.reminder_message_added
import com.gardeningapp.shared.resources.reminder_message_deleted
import com.gardeningapp.shared.resources.reminder_message_done
import com.gardeningapp.shared.resources.reminder_message_moved
import com.gardeningapp.shared.resources.reminder_message_plan_canceled
import com.gardeningapp.shared.resources.reminder_message_save_failed
import com.gardeningapp.shared.resources.reminder_message_undo_failed
import com.gardeningapp.testTiming
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.reminders.DayKind
import com.gardeningapp.ui.reminders.ReminderSheet
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class YardReminderTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val today = LocalDate(2026, 7, 6)
    private val clock = { today }

    private lateinit var repo: GardenRepository
    private lateinit var seeds: SeedRepository
    private lateinit var reminders: ReminderRepository
    private lateinit var viewModel: YardViewModel
    private var bedId = 0L

    @Before
    fun createViewModel() = runTest {
        repo = GardenRepository(db, preferences)
        seeds = SeedRepository(db, repo.crops, clock)
        reminders = ReminderRepository(db)
        repo.markAddBedTipSeen()
        bedId = repo.addBed("Bed 2", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
        viewModel = YardViewModel(repo, seeds, reminders, clock, AnimationSettings(preferences), testTiming(db))
        viewModels.put("yard", viewModel)
        viewModel.uiState.first { it.bedById(bedId) != null }
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private suspend fun awaitState(predicate: (YardUiState) -> Boolean) = viewModel.uiState.first(predicate)

    private suspend fun plant(planted: LocalDate = today.minusDays(20), row: Int = 0, packet: Long? = null): Planting {
        val id = repo.plant(
            bedId,
            BedArea.foot(row, 0),
            "Carrot",
            sowing = Sowing.Sown,
            plantCount = null,
            plantedDate = planted,
            seedPacketId = packet,
            today = today,
        )
        val state = awaitState { it.plantingById(id) != null && it.reminderBook.of(id).isNotEmpty() }
        return requireNotNull(state.plantingById(id))
    }

    private fun reminder(planting: Planting, type: ReminderType): Reminder =
        viewModel.uiState.value.reminderBook.of(planting.id).first { it.type == type }

    private suspend fun awaitMessage(textRes: StringResource): Message =
        requireNotNull(awaitState { it.message?.textRes == textRes }.message)

    private suspend fun awaitPicker(): ReminderSheet.PickDay =
        awaitState { it.reminderSheet is ReminderSheet.PickDay }.reminderSheet as ReminderSheet.PickDay

    @Test
    fun `finishing on the day takes one tap and Undo takes it back`() = runTest {
        val planting = plant(planted = today.minusDays(21))
        val thin = reminder(planting, ReminderType.Thin)

        viewModel.reminders.finish(thin.id)
        val message = awaitMessage(Res.string.reminder_message_done)
        awaitState { reminder(planting, ReminderType.Thin).isFinished }
        viewModel.undo(message)

        awaitState { !reminder(planting, ReminderType.Thin).isFinished }
    }

    @Test
    fun `finishing late asks which day first`() = runTest {
        val planting = plant(planted = today.minusDays(25))

        viewModel.reminders.finish(reminder(planting, ReminderType.Thin).id)
        val picker = awaitPicker()
        viewModel.reminders.pickDay(today.minusDays(2))

        assertEquals(DayKind.Finish, picker.kind)
        awaitState { reminder(planting, ReminderType.Thin).lastDoneDate == today.minusDays(2) }
    }

    @Test
    fun `marking a plan planted asks how much seed is left and then says how long it took last time`() = runTest {
        val last = plant(planted = today.minusDays(60), row = 1)
        viewModel.reminders.finishOn(reminder(last, ReminderType.Thin).id, today.minusDays(34))
        awaitState { reminder(last, ReminderType.Thin).isFinished }
        val packet = seeds.addPacket(PacketDraft("Carrot", null, null, SeedAmount.Full, null, null, null))
        val plan = plant(planted = today.plusDays(2), packet = packet)

        viewModel.reminders.finishOn(reminder(plan, ReminderType.Plant).id, today)
        val asked = awaitState { it.plantingOverlay is PlantingOverlay.AmountLeft }.plantingOverlay
        viewModel.editor.saveAmountLeft()

        val details = assertIs<PlantingOverlay.Details>(assertIs<PlantingOverlay.AmountLeft>(asked).next)
        assertEquals(mapOf(ReminderType.Thin to LastTime(26)), details.lastTimes)
        awaitState { it.plantingOverlay == details }
    }

    @Test
    fun `editing the date of a reminder says where it moved`() = runTest {
        val planting = plant()
        viewModel.reminders.open(reminder(planting, ReminderType.Thin).id)
        awaitState { it.reminderSheet is ReminderSheet.Edit }

        viewModel.reminders.change { it.withDue(today.plusDays(3)) }
        viewModel.reminders.save()
        val message = awaitMessage(Res.string.reminder_message_moved)

        assertEquals(today.plusDays(3), message.args[1])
        awaitState { it.reminderSheet == ReminderSheet.None }
    }

    @Test
    fun `saving after the planting was cleared says so and keeps the sheet`() = runTest {
        val planting = plant()
        viewModel.reminders.open(reminder(planting, ReminderType.Thin).id)
        awaitState { it.reminderSheet is ReminderSheet.Edit }
        viewModel.reminders.change { it.withDue(today.plusDays(3)) }
        db.plantingDao().update(db.plantingDao().getById(planting.id)!!.copy(removedDate = today))

        viewModel.reminders.save()

        awaitMessage(Res.string.reminder_message_save_failed)
    }

    @Test
    fun `deleting a reminder asks first, then can be undone`() = runTest {
        val planting = plant()
        viewModel.reminders.open(reminder(planting, ReminderType.Thin).id)
        awaitState { it.reminderSheet is ReminderSheet.Edit }

        viewModel.reminders.askDelete()
        assertIs<ReminderSheet.ConfirmDelete>(awaitState { it.reminderSheet !is ReminderSheet.Edit }.reminderSheet)
        viewModel.reminders.confirmDelete()
        val message = awaitMessage(Res.string.reminder_message_deleted)
        awaitState { state -> state.reminderBook.of(planting.id).none { it.type == ReminderType.Thin } }
        viewModel.undo(message)

        awaitState { state -> state.reminderBook.of(planting.id).any { it.type == ReminderType.Thin } }
    }

    @Test
    fun `undoing a clear puts the planting back and selects it again`() = runTest {
        val planting = plant()
        viewModel.selection.select(planting.id)
        viewModel.selection.startClearing()
        awaitState { it.plantingOverlay is PlantingOverlay.Clear }
        viewModel.editor.confirmClear()
        val message = awaitMessage(Res.string.message_crop_cleared)
        awaitState { it.plantingById(planting.id) == null && it.selected == null }

        viewModel.undo(message)

        awaitState { it.selected?.id == planting.id }
    }

    @Test
    fun `canceling a plan can be undone from its message`() = runTest {
        val plan = plant(planted = today.plusDays(5))
        viewModel.editor.startCancelingPlan(plan.id)
        awaitState { it.plantingOverlay is PlantingOverlay.Clear }

        viewModel.editor.confirmClear()
        val message = awaitMessage(Res.string.reminder_message_plan_canceled)
        awaitState { it.plantingById(plan.id) == null }
        viewModel.undo(message)

        awaitState { it.plantingById(plan.id)?.isPlanned == true }
    }

    @Test
    fun `a canceled plan whose ground was taken since can't come back`() = runTest {
        val plan = plant(planted = today.plusDays(5))
        viewModel.editor.startCancelingPlan(plan.id)
        awaitState { it.plantingOverlay is PlantingOverlay.Clear }
        viewModel.editor.confirmClear()
        val message = awaitMessage(Res.string.reminder_message_plan_canceled)
        plant()

        viewModel.undo(message)

        awaitMessage(Res.string.reminder_message_undo_failed)
        assertNull(viewModel.uiState.value.plantingById(plan.id))
    }

    @Test
    fun `adding a custom reminder saves it to her list`() = runTest {
        val planting = plant()
        viewModel.reminders.add(planting.id)
        awaitState { it.reminderSheet is ReminderSheet.Add }

        viewModel.reminders.addCustom(null)
        viewModel.reminders.change { it.copy(title = "Check for hornworms") }
        viewModel.reminders.save()
        awaitMessage(Res.string.reminder_message_added)

        // Her list and the planting's reminders reach the state separately, so wait for both.
        val state = awaitState { state ->
            state.reminderBook.saved.isNotEmpty() &&
                state.reminderBook.of(planting.id).any { it.type == ReminderType.Custom }
        }
        assertEquals("Check for hornworms", state.reminderBook.saved.single().title)
    }
}
