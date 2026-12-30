package com.gardeningapp.ui.gardens

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.clearAndAwait
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.data.plantFoot
import com.gardeningapp.data.timing.ZoneSettings
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.garden_removed
import com.gardeningapp.ui.components.Message
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
class GardensViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private val today = LocalDate(2026, 7, 6)
    private val notices = MutableStateFlow<Message?>(null)
    private lateinit var repo: GardenRepository
    private lateinit var viewModel: GardensViewModel

    @Before
    fun createViewModel() = runTest {
        repo = GardenRepository(db, preferences)
        val bed = repo.addBed("Bed 1", 4, 4, BedPlacement(0, 0))
        repo.plantFoot(bed, 0, 0, "Kale", plantedDate = today)
        repo.gardens.setZone("7b", "37206")
        val zones = ZoneSettings(preferences, InMemoryPreferences(), repo.gardens)
        viewModel = GardensViewModel(repo, zones, notices) { today }
        viewModels.put("gardens", viewModel)
        awaitState { it.gardens.size == 1 }
    }

    @After
    fun clearViewModels() = viewModels.clearAndAwait()

    private suspend fun awaitState(predicate: (GardensUiState) -> Boolean) = viewModel.uiState.first(predicate)

    private suspend fun addGarden(name: String) {
        viewModel.openAdd()
        awaitState { it.sheet is GardenSheet.Add }
        viewModel.setName(name)
        awaitState { it.canSave }
        viewModel.save(isFromSettings = false)
        awaitState { state -> state.gardens.any { it.garden.name == name } && state.isShowingMap }
    }

    @Test
    fun `a new garden starts with the open one's ZIP code and is shown`() = runTest {
        addGarden("Plot")

        val state = awaitState { it.openId == it.gardens.last().garden.id }

        assertEquals("37206" to "7b", state.gardens.last().garden.let { it.zipCode to it.zone })
    }

    @Test
    fun `a second quick tap on Save adds no second garden and says nothing went wrong`() = runTest {
        viewModel.openAdd()
        awaitState { it.sheet is GardenSheet.Add }
        viewModel.setName("Plot")
        awaitState { it.canSave }

        viewModel.save(isFromSettings = false)
        viewModel.save(isFromSettings = false)

        awaitState { it.gardens.size == 2 && it.isShowingMap }
        assertNull(notices.value)
    }

    @Test
    fun `a name another garden has can't be saved`() = runTest {
        viewModel.openAdd()
        awaitState { it.sheet is GardenSheet.Add }

        viewModel.setName("my GARDEN")

        val state = awaitState { it.takenName != null }
        assertEquals("My garden" to false, state.takenName to state.canSave)
    }

    @Test
    fun `removing a garden with Delete its history too leaves no history`() = runTest {
        addGarden("Plot")
        val mine = viewModel.uiState.value.gardens.first().garden.id
        viewModel.openEdit(mine)
        awaitState { it.sheet is GardenSheet.Edit }
        viewModel.askRemove()
        val dialog = awaitState { it.dialog is GardenDialog.Remove }.dialog
        assertEquals(1, assertIs<GardenDialog.Remove>(dialog).removal.growingCount)

        viewModel.setDeletesHistory(true)
        viewModel.confirmRemove()

        awaitState { it.gardens.size == 1 }
        notices.first { it?.textRes == Res.string.garden_removed }
        assertEquals(emptyList(), repo.observeHistory().first())
    }
}
