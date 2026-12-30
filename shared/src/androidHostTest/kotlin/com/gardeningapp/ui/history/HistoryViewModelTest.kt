package com.gardeningapp.ui.history

import androidx.lifecycle.ViewModelStore
import com.gardeningapp.MainDispatcherRule
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plantFoot
import com.gardeningapp.data.plusDays
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HistoryViewModelTest : DatabaseTestBase() {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val viewModels = ViewModelStore()
    private var today = LocalDate(2027, 5, 1)
    private val clock = { today }

    private lateinit var repo: GardenRepository
    private lateinit var viewModel: HistoryViewModel
    private var bedId = 0L

    @Before
    fun createViewModel() = runTest {
        repo = GardenRepository(db, preferences)
        bedId = repo.addBed("Bed 1", rowCount = 4, columnCount = 4, placement = BedPlacement(0, 0))
        viewModel = HistoryViewModel(repo, clock)
        viewModels.put("history", viewModel)
    }

    @After
    fun clearViewModels() = viewModels.clear()

    private suspend fun plant(column: Int, crop: String, planted: LocalDate = today.minusDays(3)) {
        repo.plantFoot(
            bedId,
            0,
            column,
            crop,
            variety = null,
            plantCount = 1,
            plantedDate = planted,
            seedPacketId = null,
            today = today,
        )
    }

    private suspend fun awaitState(predicate: (HistoryUiState) -> Boolean) = viewModel.uiState.first(predicate)

    private fun HistoryUiState.crops() = years.flatMap { it.items }.map { it.cropName }

    @Test
    fun `a new install with no beds loads with no history`() = runTest {
        repo.removeBed(bedId, today)

        val state = awaitState { it.isLoaded }

        assertFalse(state.hasHistory)
    }

    @Test
    fun `a garden with only plans has no history yet`() = runTest {
        plant(0, "Peas", planted = today.plusDays(7))

        val state = awaitState { it.isLoaded }

        assertFalse(state.hasHistory)
        assertEquals(emptyList(), state.years)
    }

    @Test
    fun `searching narrows the list without emptying the history`() = runTest {
        plant(0, "Kale")
        plant(1, "Bean")
        awaitState { it.crops().size == 2 }

        viewModel.updateQuery("ka")

        val state = awaitState { it.query == "ka" }
        assertEquals(listOf("Kale"), state.crops())
        assertTrue(state.hasHistory)
    }

    @Test
    fun `a plan joins the history once it is marked planted`() = runTest {
        plant(0, "Peas", planted = today.plusDays(1))
        val reminders = ReminderRepository(db)
        val plan = reminders.observeReminders().first().single { it.type == ReminderType.Plant }

        today = today.plusDays(1)
        viewModel.refreshToday()
        reminders.markDone(listOf(plan.id), today, today)

        assertEquals(listOf("Peas"), awaitState { it.hasHistory }.crops())
    }

    @Test
    fun `History names each garden until it is narrowed to one`() = runTest {
        val plot = repo.gardens.add("Plot")
        plant(0, "Kale")
        repo.gardens.show(plot)
        val there = repo.addBed("Far", rowCount = 4, columnCount = 4, placement = BedPlacement(0, 0))
        repo.plantFoot(there, 0, 0, "Bean", plantedDate = today.minusDays(3), today = today)
        val all = awaitState { it.crops().size == 2 }
        assertEquals(setOf("My garden", "Plot"), all.years.flatMap { it.items }.map { it.gardenName }.toSet())

        viewModel.showGarden(plot)

        val narrowed = awaitState { it.crops() == listOf("Bean") }
        assertEquals(listOf(null), narrowed.years.flatMap { it.items }.map { it.gardenName })
    }
}
