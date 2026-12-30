package com.gardeningapp.data.timing

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.DayRange
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.GrowingInfo
import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.ReminderDraft
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.ReminderSource
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.minusDays
import com.gardeningapp.data.plusDays
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TimingSuggestionsTest : DatabaseTestBase() {
    private val today = LocalDate(2026, 7, 6)
    private val asked = mutableListOf<TimingQuestion>()
    private val phoneIds = mutableSetOf<String>()
    private var reply: TimingReply = TimingReply.Found(TimingSuggestion(70, 14, 30, 21))
    private var whileAsking: suspend () -> Unit = {}
    private lateinit var garden: GardenRepository
    private lateinit var reminders: ReminderRepository
    private lateinit var zones: ZoneSettings
    private lateinit var timing: TimingSuggestions
    private var bedId = 0L

    @Before
    fun createRepositories() = runTest {
        garden = GardenRepository(db, preferences)
        reminders = ReminderRepository(db)
        zones = ZoneSettings(preferences, InMemoryPreferences(), garden.gardens)
        val client = TimingClient { question, phoneId ->
            asked += question
            phoneIds += phoneId
            whileAsking()
            reply
        }
        timing = TimingSuggestions(db, zones, client, CoroutineScope(Dispatchers.Default + SupervisorJob()))
        bedId = garden.addBed("Bed 1", 8, 4, BedPlacement(0, 0))
        zones.setZip("22030", "7b")
    }

    private suspend fun plant(
        row: Int = 0,
        planted: LocalDate = today,
        sowing: Sowing = Sowing.Sown,
        crop: String = "Carrot",
    ) = garden.plant(
        bedId,
        BedArea.foot(row, 0),
        crop,
        sowing = sowing,
        plantCount = if (sowing == Sowing.Planted) 1 else null,
        plantedDate = planted,
        seedPacketId = null,
        today = today,
    )

    private suspend fun of(plantingId: Long) =
        reminders.observeReminders().first().filter { it.plantingId == plantingId }.associateBy { it.type }

    private suspend fun zoneOf(plantingId: Long) = garden.getPlanting(plantingId)?.suggestedZone

    private suspend fun change(
        plantingId: Long,
        crop: String,
        sowing: Sowing = Sowing.Sown,
        planted: LocalDate = today,
        variety: String? = null,
    ) = garden.updatePlanting(
        plantingId,
        crop,
        variety,
        sowing,
        if (sowing == Sowing.Planted) 1 else null,
        planted,
        null,
        null,
        today,
    )

    @Test
    fun `a suggestion fills the dates and remembers its zone`() = runTest {
        val id = plant()

        val result = timing.suggest(id, today)

        assertIs<SuggestionResult.Added>(result)
        assertEquals(today.plusDays(70), of(id).getValue(ReminderType.Harvest).dueDate)
        assertEquals(today.plusDays(14), of(id).getValue(ReminderType.Thin).dueDate)
        assertEquals("7b", zoneOf(id))
        assertEquals(listOf(TimingQuestion("Carrot", null, Sowing.Sown, 7)), asked)
    }

    @Test
    fun `the same crop asks only once, offline too`() = runTest {
        val first = plant()
        val second = plant(row = 1, crop = " carrot ")
        timing.suggest(first, today)
        reply = TimingReply.Failed(SuggestionError.Offline)

        val result = timing.suggest(second, today)

        assertIs<SuggestionResult.Added>(result)
        assertEquals(1, asked.size)
        assertEquals(today.plusDays(70), of(second).getValue(ReminderType.Harvest).dueDate)
    }

    @Test
    fun `undo puts every reminder back and keeps the answer`() = runTest {
        val id = plant(sowing = Sowing.Sown)
        reply = TimingReply.Found(TimingSuggestion(70, null, null, null))
        val before = of(id)
        val added = assertIs<SuggestionResult.Added>(timing.suggest(id, today))

        reminders.undos.undo(added.undo)

        assertEquals(before, of(id))
        assertNull(zoneOf(id))
        timing.suggest(id, today)
        assertEquals(1, asked.size)
    }

    @Test
    fun `a failure and a missing zone change nothing`() = runTest {
        val id = plant()
        val before = of(id)
        reply = TimingReply.Failed(SuggestionError.DailyLimit)

        assertEquals(SuggestionResult.Failed(SuggestionError.DailyLimit), timing.suggest(id, today))
        db.gardenDao().getActive().forEach { db.gardenDao().update(it.copy(zipCode = null, zone = null)) }
        assertEquals(SuggestionResult.NoZone, timing.suggest(id, today))
        assertEquals(before, of(id))
        assertNull(zoneOf(id))
    }

    @Test
    fun `a planting that changed while loading is left alone`() = runTest {
        val changed = plant()
        val cleared = plant(row = 1, crop = "Beet")
        whileAsking = { change(changed, "Radish") }
        assertEquals(SuggestionResult.Gone, timing.suggest(changed, today))
        whileAsking = { garden.clearSquare(cleared, today, null) }

        assertEquals(SuggestionResult.Gone, timing.suggest(cleared, today))
        assertNull(zoneOf(changed))
        assertEquals(today.plusDays(21), of(changed).getValue(ReminderType.Thin).dueDate)
    }

    @Test
    fun `a suggestion uses the zone of the garden the planting is in`() = runTest {
        val plot = garden.gardens.add("Plot")
        garden.gardens.show(plot)
        zones.setZip("97201", "9a")
        bedId = garden.addBed("Bed 1", 8, 4, BedPlacement(0, 0))
        val id = plant()
        garden.gardens.show(garden.gardens.all.first().first().id)

        timing.suggest(id, today)

        assertEquals(9, asked.single().zone)
        assertEquals("9a", zoneOf(id))
    }

    @Test
    fun `one phone keeps one ID`() = runTest {
        timing.suggest(plant(), today)
        timing.suggest(plant(row = 1, crop = "Beet"), today)

        assertEquals(2, asked.size)
        assertEquals(1, phoneIds.size)
    }

    @Test
    fun `fertilize switched off is offered with its dates and added on request`() = runTest {
        val id = plant()
        timing.suggest(id, today)
        val offered = of(id).getValue(ReminderType.Fertilize)

        timing.addFertilize(id, today)

        val added = of(id).getValue(ReminderType.Fertilize)
        assertEquals(false, offered.isKept)
        assertEquals(true, added.isKept)
        assertEquals(today.plusDays(30), added.dueDate)
        assertEquals(21, added.everyDays)
    }

    @Test
    fun `another crop drops the suggested dates and brings back what was removed`() = runTest {
        val id = plant()
        reply = TimingReply.Found(TimingSuggestion(70, null, 30, 21))
        timing.suggest(id, today)
        assertNull(of(id)[ReminderType.Thin])

        change(id, "Radish")

        val after = of(id)
        assertNull(zoneOf(id))
        assertNull(after.getValue(ReminderType.Harvest).dueDate)
        assertEquals(today.plusDays(21), after.getValue(ReminderType.Thin).dueDate)
        assertEquals(today.plusDays(28), after.getValue(ReminderType.Fertilize).dueDate)
        assertEquals(ReminderSource.Usual, after.getValue(ReminderType.Fertilize).source)
    }

    @Test
    fun `a changed sowing drops the suggestion but keeps a date she set`() = runTest {
        val id = plant()
        timing.suggest(id, today)
        val harvest = of(id).getValue(ReminderType.Harvest)
        reminders.update(harvest.id, ReminderDraft(today.plusDays(80)))

        change(id, "Carrot", Sowing.Planted)

        assertNull(zoneOf(id))
        assertEquals(today.plusDays(80), of(id).getValue(ReminderType.Harvest).dueDate)
        assertNull(of(id)[ReminderType.Thin])
    }

    @Test
    fun `a crop now set out as plants gets no Thin back`() = runTest {
        reply = TimingReply.Found(TimingSuggestion(70, null, 30, 21))
        val id = plant()
        timing.suggest(id, today)
        assertNull(of(id)[ReminderType.Thin])

        change(id, "Carrot", Sowing.Planted)

        assertNull(of(id)[ReminderType.Thin])
    }

    @Test
    fun `a date she set stays in To do when the plan is planted long ago`() = runTest {
        val id = plant(planted = today.plusDays(1))
        timing.suggest(id, today)
        val harvest = of(id).getValue(ReminderType.Harvest)
        reminders.update(harvest.id, ReminderDraft(harvest.dueDate?.plusDays(10)))
        val plan = of(id).getValue(ReminderType.Plant)

        reminders.markDone(listOf(plan.id), today.minusDays(85), today)

        assertEquals(false, of(id).getValue(ReminderType.Harvest).isDismissed)
    }

    @Test
    fun `leaving while it loads still saves the dates`() = runTest {
        val id = plant()
        val answer = CompletableDeferred<Unit>()
        whileAsking = { answer.await() }
        val caller = launch(Dispatchers.Default) { timing.suggest(id, today) }
        timing.requests.first { it[id] != null }

        caller.cancelAndJoin()
        answer.complete(Unit)
        timing.requests.first { it[id] == null }

        assertEquals("7b", zoneOf(id))
    }

    @Test
    fun `a saved answer follows a renamed crop and variety`() = runTest {
        val id = plant()
        change(id, "Carrot", variety = "Nantes")
        timing.suggest(id, today)
        val answer = assertNotNull(timing.savedFor(id))
        val cropId = assertNotNull(garden.getPlanting(id)).cropId

        garden.crops.renameVariety(cropId, "Nantes", "Scarlet Nantes")
        assertEquals(answer, timing.savedFor(id))

        garden.crops.renameCrop(cropId, "Carrots")
        assertEquals(answer, timing.savedFor(id))
    }

    @Test
    fun `taking away the packet's date leaves the suggested one, not none`() = runTest {
        val seeds = SeedRepository(db, garden.crops) { today }
        val info = GrowingInfo(daysToMaturity = DayRange(55, 60))
        val draft = PacketDraft("Carrot", null, null, SeedAmount.Full, null, null, null, info)
        val packet = seeds.addPacket(draft)
        val id = garden.plant(
            bedId,
            BedArea.foot(0, 0),
            "Carrot",
            sowing = Sowing.Sown,
            plantCount = null,
            plantedDate = today,
            seedPacketId = packet,
            today = today,
        )
        timing.suggest(id, today)
        assertEquals(today.plusDays(55), of(id).getValue(ReminderType.Harvest).dueDate)

        seeds.updatePacket(packet, draft.copy(growing = GrowingInfo()))

        assertEquals(today.plusDays(70), of(id).getValue(ReminderType.Harvest).dueDate)
        assertEquals(ReminderSource.Suggested, of(id).getValue(ReminderType.Harvest).source)
    }

    @Test
    fun `notes and a new date keep the suggestion`() = runTest {
        val id = plant()
        timing.suggest(id, today)

        change(id, "Carrot", planted = today.minusDays(40))

        assertEquals("7b", zoneOf(id))
        assertEquals(today.plusDays(30), of(id).getValue(ReminderType.Harvest).dueDate)
        assertEquals(true, of(id).getValue(ReminderType.Thin).isDismissed)
        assertEquals(today.plusDays(11), of(id).getValue(ReminderType.Fertilize).dueDate)
    }

    @Test
    fun `marking a plan planted late doesn't show a suggested day as late`() = runTest {
        val id = plant(planted = today.plusDays(1))
        timing.suggest(id, today)
        val plan = of(id).getValue(ReminderType.Plant)

        reminders.markDone(listOf(plan.id), today.minusDays(30), today)

        assertEquals(true, of(id).getValue(ReminderType.Thin).isDismissed)
        assertEquals(today.plusDays(40), of(id).getValue(ReminderType.Harvest).dueDate)
    }

    @Test
    fun `packet days replace a suggested harvest date, and a packet without them doesn't`() = runTest {
        val seeds = SeedRepository(db, garden.crops)
        suspend fun packet(days: DayRange?) = seeds.addPacket(
            PacketDraft("Carrot", null, null, SeedAmount.Full, null, null, null, GrowingInfo(daysToMaturity = days)),
        )
        val id = plant()
        timing.suggest(id, today)
        val bare = packet(null)
        val dated = packet(DayRange(55, 60))

        suspend fun from(packetId: Long) =
            garden.updatePlanting(id, "Carrot", null, Sowing.Sown, null, today, null, packetId, today)

        from(bare)
        assertEquals(today.plusDays(70), of(id).getValue(ReminderType.Harvest).dueDate)
        from(dated)
        assertEquals(today.plusDays(55), of(id).getValue(ReminderType.Harvest).dueDate)
        assertEquals(ReminderSource.Packet, of(id).getValue(ReminderType.Harvest).source)
    }

    @Test
    fun `the saved suggestion can be read back for a planting`() = runTest {
        val id = plant()
        assertNull(timing.savedFor(id))

        timing.suggest(id, today)

        assertNotNull(timing.savedFor(id))
    }
}
