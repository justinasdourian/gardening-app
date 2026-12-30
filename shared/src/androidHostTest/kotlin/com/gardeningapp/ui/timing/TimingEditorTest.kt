package com.gardeningapp.ui.timing

import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.data.Planting
import com.gardeningapp.data.plantFoot
import com.gardeningapp.data.timing.SuggestionError
import com.gardeningapp.data.timing.TimingClient
import com.gardeningapp.data.timing.TimingReply
import com.gardeningapp.data.timing.ZoneSettings
import com.gardeningapp.testTiming
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.ZoneFormState
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Each garden has its own ZIP code, and a suggestion is for the one the planting is in. */
@RunWith(RobolectricTestRunner::class)
class TimingEditorTest : DatabaseTestBase() {
    private val today = LocalDate(2026, 7, 6)
    private val scope = CoroutineScope(Dispatchers.Default)
    private val asked = MutableStateFlow<Int?>(null)

    private lateinit var repo: GardenRepository
    private lateinit var zones: ZoneSettings
    private lateinit var editor: TimingEditor
    private var planting: Planting? = null
    private var plot = 0L

    @Before
    fun createPlanting() = runTest {
        repo = GardenRepository(db, preferences)
        val bed = repo.addBed("Bed 1", 4, 4, BedPlacement(0, 0))
        val id = repo.plantFoot(bed, 0, 0, "Carrot", plantedDate = today)
        planting = repo.getPlanting(id)
        plot = repo.gardens.add("Plot")
        zones = ZoneSettings(preferences, InMemoryPreferences(), repo.gardens)
        val client = TimingClient { request, _ ->
            asked.value = request.zone
            TimingReply.Failed(SuggestionError.Offline)
        }
        editor = TimingEditor(
            testTiming(db, zones, client),
            scope,
            MutableStateFlow<Message?>(null),
            { today },
            { planting },
            showDetails = {},
        )
    }

    @After
    fun stop() = scope.cancel()

    private suspend fun places() = repo.gardens.all.first().map { it.zipCode to it.zone }

    @Test
    fun `a planting outside the open garden asks for its own garden's ZIP code`() = runTest {
        repo.gardens.setGardenZone(plot, "9a", "33101")
        repo.gardens.show(plot)

        editor.ask(requireNotNull(planting).id)
        editor.zones.form.first { it != null }
        editor.zones.changeZip("37206")
        editor.zones.form.first { it?.canSave == true }
        editor.saveZone()
        editor.zones.form.first { it == null }
        asked.first { it != null }

        assertEquals("37206", places().first().first)
        assertEquals("33101" to "9a", places().last())
    }

    @Test
    fun `the open garden having no zone doesn't matter for a planting in one that does`() = runTest {
        repo.gardens.setGardenZone(repo.gardens.all.first().first().id, "7b", "37206")
        repo.gardens.show(plot)

        editor.ask(requireNotNull(planting).id)
        asked.first { it != null }

        assertNull(editor.zones.form.first<ZoneFormState?> { true })
        assertEquals(null to null, places().last())
    }
}
