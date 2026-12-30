package com.gardeningapp.ui.yard

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.AnimationSettings
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.timing.SuggestionError
import com.gardeningapp.data.timing.SuggestionRequest
import com.gardeningapp.data.timing.TimingClient
import com.gardeningapp.data.timing.TimingReply
import com.gardeningapp.data.timing.TimingSuggestion
import com.gardeningapp.data.timing.ZoneSettings
import com.gardeningapp.data.timing.ZoneTable
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.suggestion_added
import com.gardeningapp.testTiming
import kotlin.test.assertEquals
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

/** Asking for suggested timing from the map. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class YardTimingTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val today = LocalDate(2026, 7, 6)
    private var reply: TimingReply = TimingReply.Found(TimingSuggestion(70, 14, 30, 21))
    private lateinit var zones: ZoneSettings
    private lateinit var viewModel: YardViewModel
    private var id = 0L

    @Before
    fun createViewModel() = runTest {
        val repo = GardenRepository(db, preferences)
        repo.markAddBedTipSeen()
        val bedId = repo.addBed("Bed 2", rowCount = 8, columnCount = 4, placement = BedPlacement(0, 0))
        zones = ZoneSettings(preferences, InMemoryPreferences(), repo.gardens)
        viewModel = YardViewModel(
            repo,
            SeedRepository(db, repo.crops) { today },
            ReminderRepository(db),
            { today },
            AnimationSettings(preferences),
            testTiming(db, zones, TimingClient { _, _ -> reply }),
        )
        viewModels.put("yard", viewModel)
        id = repo.plant(
            bedId,
            BedArea.foot(0, 0),
            "Carrot",
            sowing = Sowing.Sown,
            plantCount = null,
            plantedDate = today,
            seedPacketId = null,
            today = today,
        )
        awaitState { it.plantingById(id) != null && it.reminderBook.of(id).isNotEmpty() && it.timing.isOn }
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private suspend fun awaitState(predicate: (YardUiState) -> Boolean) = viewModel.uiState.first(predicate)

    private fun harvestDate() =
        viewModel.uiState.value.reminderBook.of(id).first { it.type == ReminderType.Harvest }.dueDate

    @Test
    fun `the first time asks for a ZIP code, then fills the dates with Undo`() = runTest {
        ZoneTable.zoneFor("37206")

        viewModel.timing.ask(id)
        awaitState { it.timing.zoneForm != null }
        viewModel.timing.zones.changeZip("37206")
        awaitState { it.timing.zoneForm?.canSave == true }
        viewModel.timing.saveZone()

        val message = requireNotNull(awaitState { it.message?.textRes == Res.string.suggestion_added }.message)
        awaitState { harvestDate() != null }
        viewModel.undo(message)
        awaitState { harvestDate() == null }
    }

    @Test
    fun `closing the ZIP code sheet asks nothing`() = runTest {
        viewModel.timing.ask(id)
        awaitState { it.timing.zoneForm != null }

        viewModel.timing.zones.close()

        awaitState { it.timing.zoneForm == null }
        assertNull(viewModel.uiState.value.timing.requests[id])
    }

    @Test
    fun `a failure is kept until the details close`() = runTest {
        zones.setZone("7b")
        reply = TimingReply.Failed(SuggestionError.Offline)

        viewModel.timing.askFromTray(id)
        val failed = awaitState { it.timing.requests[id] is SuggestionRequest.Failed }

        assertEquals(SuggestionError.Offline, (failed.timing.requests[id] as SuggestionRequest.Failed).error)
        viewModel.timing.forgetFailure(id)
        awaitState { id !in it.timing.requests }
    }

    @Test
    fun `a ZIP code the table doesn't have is not saved with the zone picked for it`() = runTest {
        viewModel.timing.zones.open()
        awaitState { it.timing.zoneForm != null }
        viewModel.timing.zones.changeZip("00000")
        awaitState { it.timing.zoneForm?.isZipUnknown == true }

        viewModel.timing.zones.pick("7b")
        viewModel.timing.zones.save()

        zones.zone.first { it == "7b" }
        assertNull(zones.zipCode.first())
    }
}
