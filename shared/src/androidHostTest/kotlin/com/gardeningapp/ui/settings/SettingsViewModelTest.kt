package com.gardeningapp.ui.settings

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.data.ReminderDraft
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.UsualReminder
import com.gardeningapp.data.plusDays
import com.gardeningapp.notifications.NotificationStore
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.reminder_message_type_off_none
import com.gardeningapp.testTiming
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
class SettingsViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val today = LocalDate(2026, 7, 6)
    private val clock = { today }
    private val store = NotificationStore(InMemoryPreferences(), InMemoryPreferences())
    private var isBlocked = false
    private lateinit var garden: GardenRepository
    private lateinit var reminders: ReminderRepository
    private lateinit var viewModel: SettingsViewModel
    private var plantingId = 0L

    @Before
    fun createViewModel() = runTest {
        garden = GardenRepository(db, preferences)
        reminders = ReminderRepository(db)
        val bedId = garden.addBed("Bed 2", 8, 4, BedPlacement(0, 0))
        plantingId = garden.plant(
            bedId,
            BedArea.foot(0, 0),
            "Carrot",
            sowing = Sowing.Sown,
            plantCount = null,
            plantedDate = today,
            seedPacketId = null,
            today = today,
        )
        viewModel =
            SettingsViewModel(reminders, store, {
                isBlocked
            }, clock, AnimationSettings(preferences), testTiming(db).zones)
        viewModels.put("settings", viewModel)
        awaitState { it.isLoaded }
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private suspend fun awaitState(predicate: (SettingsUiState) -> Boolean) = viewModel.uiState.first(predicate)

    private fun usual(type: ReminderType) = viewModel.uiState.value.usual.getValue(type)

    @Test
    fun `switching a type off says so, with Undo`() = runTest {
        viewModel.setTypeOn(ReminderType.Thin, false)

        val message = requireNotNull(awaitState { it.message != null }.message)

        assertEquals(Res.string.reminder_message_type_off_none, message.textRes)
        awaitState { it.usual[ReminderType.Thin]?.isOn == false }
        viewModel.undo(message)
        awaitState { it.usual[ReminderType.Thin]?.isOn == true }
    }

    @Test
    fun `switching Plant off says nothing`() = runTest {
        viewModel.setTypeOn(ReminderType.Plant, false)

        awaitState { it.usual[ReminderType.Plant]?.isOn == false }

        assertNull(viewModel.uiState.value.message)
    }

    @Test
    fun `saving a usual timing changes it for new plantings, and Reset brings the default back`() = runTest {
        viewModel.edit(ReminderType.Thin)
        viewModel.change { it.withDays(18) }
        viewModel.save()
        awaitState { it.usual[ReminderType.Thin]?.days == 18 }
        assertTrue(viewModel.uiState.value.isChanged)

        viewModel.askReset()
        viewModel.confirmReset()

        awaitState { !it.isChanged }
        assertEquals(UsualReminder.default(ReminderType.Thin), usual(ReminderType.Thin))
    }

    @Test
    fun `a reminder of hers can be renamed, deleted and brought back`() = runTest {
        reminders.add(
            plantingId,
            ReminderType.Custom,
            ReminderDraft(today.plusDays(42), title = "Check for hornworms"),
        )
        val saved = awaitState { it.saved.isNotEmpty() }.saved.single()

        viewModel.editSaved(saved.id)
        viewModel.change { it.withTitle("Look for hornworms") }
        viewModel.save()
        awaitState { it.saved.single().title == "Look for hornworms" }

        viewModel.editSaved(saved.id)
        viewModel.askDeleteSaved()
        viewModel.confirmDeleteSaved()
        val message = requireNotNull(awaitState { it.saved.isEmpty() && it.message != null }.message)
        viewModel.undo(message)

        awaitState { it.saved.size == 1 }
    }

    @Test
    fun `the switch reads off while the phone blocks notifications`() = runTest {
        assertTrue(viewModel.uiState.value.isSwitchOn)

        isBlocked = true
        viewModel.refresh()

        awaitState { it.isBlocked }
        assertFalse(viewModel.uiState.value.isSwitchOn)
    }

    @Test
    fun `her switch is saved`() = runTest {
        viewModel.setNotifying(false)

        awaitState { !it.isNotifying }

        assertFalse(store.isOn.first())
    }

    @Test
    fun `the harvest basket switch is saved with her preferences`() = runTest {
        val atFirst = viewModel.uiState.value.isHarvestBasketOn

        viewModel.setHarvestBasketOn(false)
        awaitState { !it.isHarvestBasketOn }

        assertTrue(atFirst)
        assertFalse(AnimationSettings(preferences).isHarvestBasketOn.first())
    }
}
