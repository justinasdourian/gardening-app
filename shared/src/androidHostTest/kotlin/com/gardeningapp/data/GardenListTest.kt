package com.gardeningapp.data

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GardenListTest : DatabaseTestBase() {
    private val april = LocalDate(2026, 4, 15)
    private val july = LocalDate(2026, 7, 20)

    private lateinit var repo: GardenRepository
    private lateinit var gardens: GardenList

    @Before
    fun createRepository() {
        repo = GardenRepository(db, preferences)
        gardens = repo.gardens
    }

    private suspend fun names(): List<String> = gardens.all.first().map { it.name }

    private suspend fun openGarden(): Garden = assertNotNull(gardens.openGarden.first())

    private suspend fun addBed(name: String = "Bed 1", x: Int = 0): Long = repo.addBed(name, 4, 4, BedPlacement(x, 0))

    /** Makes "My garden" and "Plot", and leaves the first open. */
    private suspend fun twoGardens(): Pair<Long, Long> {
        val plot = gardens.add("Plot")
        return openGarden().id to plot
    }

    @Test
    fun `there is no garden until something needs one`() = runTest {
        assertNull(gardens.openGarden.first())
        assertEquals(emptyList(), repo.observeYard().first())
        assertEquals("Bed 1", repo.nextDefaultBedName())

        addBed()

        assertEquals("My garden", openGarden().name)
    }

    @Test
    fun `the map's beds update only when they change`() = runTest {
        val lists = Channel<List<String>>(Channel.UNLIMITED)
        val watching = launch(Dispatchers.Default) {
            repo.observeYard().collect { beds -> lists.send(beds.map { it.name }) }
        }
        assertEquals(emptyList(), lists.receive())

        addBed()

        assertEquals(listOf("Bed 1"), lists.receive())
        watching.cancel()
    }

    @Test
    fun `a bed that can't be added leaves no garden behind`() = runTest {
        assertFailsWith<IllegalArgumentException> { addBed(name = " ") }

        assertEquals(emptyList(), names())
    }

    @Test
    fun `adding a garden keeps the first one and copies its ZIP code`() = runTest {
        addBed()
        gardens.setZone("7b", "37206")

        gardens.add(" Community  plot ")

        assertEquals(listOf("My garden", "Community plot"), names())
        assertEquals("My garden", openGarden().name)
        val plot = gardens.all.first().last()
        assertEquals("37206" to "7b", plot.zipCode to plot.zone)
    }

    @Test
    fun `garden names are unique ignoring case and at most 30 characters`() = runTest {
        val (mine, plot) = twoGardens()

        assertFailsWith<GardenNameTakenException> { gardens.add("PLOT") }
        assertFailsWith<GardenNameTakenException> { gardens.rename(mine, "plot") }
        assertFailsWith<IllegalArgumentException> { gardens.add("x".repeat(31)) }
        gardens.rename(plot, "🌱".repeat(30))
    }

    @Test
    fun `an eleventh garden can't be added`() = runTest {
        repeat(9) { gardens.add("Garden ${it + 2}") }

        assertFailsWith<GardenLimitException> { gardens.add("Eleventh") }
        assertEquals(10, names().size)
    }

    @Test
    fun `two gardens can have a bed of the same name in the same place`() = runTest {
        val first = addBed()
        val plot = gardens.add("Plot")
        gardens.show(plot)

        val second = addBed()

        assertEquals(listOf(second), repo.observeYard().first().map { it.id })
        assertEquals(listOf(first, second), repo.observeAllBeds().first().map { it.id })
        assertFailsWith<BedNameTakenException> { addBed(x = 10) }
        assertFailsWith<BedOverlapException> { addBed(name = "Other") }
    }

    @Test
    fun `each garden has its own 20 beds`() = runTest {
        repeat(20) { repo.addBed("Bed ${it + 1}", 1, 1, BedPlacement(it * 2, 0)) }
        assertFailsWith<BedLimitException> { addBed("One more", x = 100) }

        gardens.show(gardens.add("Plot"))

        assertEquals("Bed 1", repo.nextDefaultBedName())
        addBed()
    }

    @Test
    fun `removing a garden clears crops, cancels plans and keeps the history`() = runTest {
        val (mine, plot) = twoGardens()
        gardens.show(plot)
        val bed = addBed()
        val growing = repo.plantFoot(bed, 0, 0, "Kale", plantedDate = april, notes = "Curly")
        val harvested = repo.plantFoot(bed, 0, 1, "Bean", plantedDate = april)
        repo.harvests.log(harvested, july.plusDays(1), details = null, today = july.plusDays(1))
        val planned = repo.plantFoot(bed, 1, 0, "Leek", plantedDate = july.plusDays(9), today = july)

        gardens.remove(plot, july)

        assertEquals(listOf("My garden"), names())
        assertEquals(mine, openGarden().id)
        assertEquals(july, repo.getPlanting(growing)?.removedDate)
        assertEquals("Curly", repo.getPlanting(growing)?.notes)
        assertEquals(july.plusDays(1), repo.getPlanting(harvested)?.removedDate)
        assertEquals(true, repo.getPlanting(planned)?.isCanceled)
        assertEquals(setOf("Kale", "Bean"), repo.observeHistory().first().map { it.planting.cropName }.toSet())
        assertEquals(july, db.gardenDao().getById(plot)?.removedDate)
        assertEquals(july, db.bedDao().getById(bed)?.archivedDate)
    }

    @Test
    fun `a garden where nothing was ever planted is deleted with its beds`() = runTest {
        val (_, plot) = twoGardens()
        gardens.show(plot)
        val bed = addBed()

        gardens.remove(plot, july)

        assertNull(db.gardenDao().getById(plot))
        assertNull(db.bedDao().getById(bed))
    }

    @Test
    fun `her only garden can't be removed`() = runTest {
        addBed()

        assertFailsWith<LastGardenException> { gardens.remove(openGarden().id, july) }
    }

    @Test
    fun `a moved bed takes its plantings to open ground and can be undone`() = runTest {
        val (mine, plot) = twoGardens()
        val bed = addBed()
        val planting = repo.plantFoot(bed, 0, 0, "Kale", plantedDate = april)
        gardens.show(plot)
        addBed()
        val before = db.bedDao().getById(bed)

        val move = gardens.moveBed(bed, plot)

        val moved = assertNotNull(db.bedDao().getById(bed))
        assertEquals(plot, moved.gardenId)
        assertEquals("Bed 2", moved.name)
        val (there, other) = repo.observeYard().first().partition { it.id == bed }
        assertTrue(other.none { it.footprint.overlaps(there.single().footprint) })
        assertEquals(bed, repo.getPlanting(planting)?.bedId)

        gardens.undoMove(move)

        assertEquals(before, db.bedDao().getById(bed))
        assertEquals(mine, before?.gardenId)
    }

    @Test
    fun `a move can't be undone onto ground that has been taken`() = runTest {
        val (_, plot) = twoGardens()
        val bed = addBed()
        val move = gardens.moveBed(bed, plot)
        addBed("Newer")

        assertFailsWith<IllegalStateException> { gardens.undoMove(move) }

        assertEquals(plot, db.bedDao().getById(bed)?.gardenId)
    }

    @Test
    fun `only the latest move of a bed can be undone`() = runTest {
        val (_, plot) = twoGardens()
        val balcony = gardens.add("Balcony")
        val bed = addBed()
        val first = gardens.moveBed(bed, plot)
        gardens.moveBed(bed, balcony)

        assertFailsWith<IllegalStateException> { gardens.undoMove(first) }

        assertEquals(balcony, db.bedDao().getById(bed)?.gardenId)
    }

    @Test
    fun `a bed can't move into a full garden`() = runTest {
        val (_, plot) = twoGardens()
        gardens.show(plot)
        repeat(20) { repo.addBed("Bed ${it + 1}", 1, 1, BedPlacement(it * 2, 0)) }
        gardens.show(gardens.all.first().first().id)
        val bed = addBed()

        assertFailsWith<BedLimitException> { gardens.moveBed(bed, plot) }
    }

    @Test
    fun `a ZIP code saved in settings moves to the first garden`() = runTest {
        val zip = stringPreferencesKey("zip_code")
        val zone = stringPreferencesKey("zone")
        preferences.edit {
            it[zip] = "22030"
            it[zone] = "7a"
        }

        val garden = openGarden()

        assertEquals(Triple("My garden", "22030", "7a"), Triple(garden.name, garden.zipCode, garden.zone))
        assertNull(preferences.data.first()[zip])
        assertNull(preferences.data.first()[zone])
    }

    @Test
    fun `a new ZIP code isn't overwritten by the one saved in settings`() = runTest {
        preferences.edit {
            it[stringPreferencesKey("zip_code")] = "22030"
            it[stringPreferencesKey("zone")] = "7a"
        }

        gardens.setZone("8b", "97201")

        assertEquals("97201" to "8b", openGarden().let { it.zipCode to it.zone })
    }

    @Test
    fun `an Undo from before rows had IDs keeps the reminder's own`() = runTest {
        val planting = repo.plantFoot(addBed(), 0, 0, "Kale", plantedDate = april)
        val row = db.reminderDao().getForPlanting(planting).first()

        repo.undos.undo(GardenUndo(reminders = listOf(row.copy(uid = ""))))

        assertEquals(row, db.reminderDao().getById(row.id))
    }

    private fun packet(amount: SeedAmount) = PacketDraft(
        cropName = "Kale",
        variety = null,
        year = null,
        amount = amount,
        seedCount = null,
        source = null,
        notes = null,
    )

    @Test
    fun `an edit keeps the row's permanent ID`() = runTest {
        val seeds = SeedRepository(db, repo.crops) { april }
        val reminders = ReminderRepository(db)
        val bed = addBed()
        val packet = seeds.addPacket(packet(SeedAmount.Full))
        val planting = repo.plantFoot(bed, 0, 0, "Kale", plantedDate = april, seedPacketId = packet)
        val ids = suspend {
            listOf(
                db.bedDao().getById(bed)?.uid,
                db.plantingDao().getById(planting)?.uid,
                db.seedPacketDao().getById(packet)?.uid,
            ) + db.reminderDao().getForPlanting(planting).map { it.uid }
        }
        val before = ids()

        repo.renameBed(bed, "Herbs")
        seeds.updatePacket(packet, packet(SeedAmount.Low))
        repo.updatePlanting(
            planting,
            "Kale",
            variety = "Lacinato",
            sowing = Sowing.Planted,
            plantCount = 2,
            plantedDate = april.plusDays(1),
            notes = null,
            seedPacketId = packet,
            today = july,
        )
        val harvest = db.reminderDao().getForPlanting(planting).first { it.type == ReminderType.Harvest }
        reminders.undos.undo(reminders.markDone(listOf(harvest.id), july, july))

        assertEquals(before, ids())
        assertTrue(before.size > 3)
        assertNotEquals(before[0], before[1])
    }
}
