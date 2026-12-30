package com.gardeningapp.data.online

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.data.PacketDraft
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.currentDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class GardenSaverTest : DatabaseTestBase() {
    private val server = FakeAccountServer()
    private val auth = FakeSignIn()
    private var savesAsked = 0

    private val garden by lazy { GardenRepository(db, preferences) }
    private val account by lazy { AccountStore(InMemoryPreferences()) }

    private fun saver(scope: TestScope) = GardenSaver(
        db = db,
        preferences = preferences,
        records = RecordStore(db, preferences),
        account = account,
        client = server,
        auth = auth,
        phoneId = { "phone" },
        scope = scope.backgroundScope,
        saveLater = { savesAsked++ },
        clock = Clock.System,
        quiet = 3.seconds,
    )

    private suspend fun signedIn() {
        server.accountId = "account"
        account.signedIn("account", "robin@example.com")
    }

    private suspend fun addKale(): Long {
        val bed = garden.addBed("Herbs", 4, 4, BedPlacement(0, 0, 0))
        plant(bed, 0, "Kale")
        return bed
    }

    private suspend fun plant(bed: Long, left: Int, crop: String) {
        garden.plant(
            bedId = bed,
            area = BedArea(left, 0, 96, 96),
            cropName = crop,
            plantedDate = currentDate(),
            seedPacketId = null,
            today = currentDate(),
        )
    }

    private fun sent() = server.saves.flatten()

    private fun kinds() = sent().map { it.kind }.sorted()

    @Test
    fun `with nothing of hers yet, nothing is made online`() = runTest {
        signedIn()

        assertTrue(saver(this).save())

        assertEquals(emptyMap(), server.collections)
        assertEquals(0, savesAsked)
    }

    @Test
    fun `the first save sends everything and marks it complete`() = runTest {
        signedIn()
        addKale()

        assertTrue(saver(this).save())

        assertEquals(setOf("garden", "seeds", "settings"), server.collections.values.map { it.kind }.toSet())
        assertTrue(server.collections.values.all { it.isReady })
        assertNotNull(account.current().lastSavedAt)
        assertNull(account.current().unsavedSince)
    }

    @Test
    fun `saving again with no change sends nothing`() = runTest {
        signedIn()
        addKale()
        val saver = saver(this)
        saver.save()
        server.saves.clear()

        saver.save()

        assertEquals(emptyList(), server.saves)
    }

    @Test
    fun `an added, edited and deleted record are each sent`() = runTest {
        signedIn()
        val bed = addKale()
        val saver = saver(this)
        saver.save()
        server.saves.clear()

        plant(bed, 96, "Beet")
        saver.save()
        assertEquals(setOf("crop", "planting", "reminder", "sowing"), kinds().toSet())
        server.saves.clear()

        garden.renameBed(bed, "Greens")
        saver.save()
        assertEquals(listOf("bed"), kinds())
        server.saves.clear()

        SeedRepository(db, garden.crops).addPacket(testPacket("Kale"))
        saver.save()
        server.saves.clear()
        db.openHelper.writableDatabase.execSQL("DELETE FROM seed_packets")
        saver.save()
        assertEquals(listOf("packet" to null), sent().map { it.kind to it.contents })
    }

    @Test
    fun `a record that returns after its deletion was saved is sent again`() = runTest {
        signedIn()
        addKale()
        val saver = saver(this)
        SeedRepository(db, garden.crops).addPacket(testPacket("Kale"))
        saver.save()
        val before = server.live().size
        val row = db.recordDao().packets().single()
        db.recordDao().delete(row)
        saver.save()

        // Undo puts the same row back.
        db.recordDao().insert(row)
        assertTrue(saver.save())

        assertEquals(before, server.live().size)
        assertEquals(SaveStatus.Idle, saver.status.value)
    }

    @Test
    fun `a save whose answer never arrived is finished by the next`() = runTest {
        signedIn()
        val bed = addKale()
        val saver = saver(this)
        server.isNextReplyLost = true
        assertFalse(saver.save())
        garden.renameBed(bed, "Greens")

        assertTrue(saver.save())

        assertTrue(server.live().values.any { it.toString().contains("Greens") })
    }

    @Test
    fun `an Undo after a save that was never answered brings the record back`() = runTest {
        signedIn()
        addKale()
        SeedRepository(db, garden.crops).addPacket(testPacket("Kale"))
        val saver = saver(this)
        saver.save()
        val row = db.recordDao().packets().single()
        db.recordDao().delete(row)
        server.isNextReplyLost = true
        saver.save()

        db.recordDao().insert(row)
        assertTrue(saver.save())

        assertEquals(1, server.live().values.count { "cropId" in it })
    }

    @Test
    fun `an Undo of an addition that was never answered deletes it`() = runTest {
        signedIn()
        addKale()
        val saver = saver(this)
        saver.save()
        SeedRepository(db, garden.crops).addPacket(testPacket("Kale"))
        server.isNextReplyLost = true
        saver.save()

        db.recordDao().delete(db.recordDao().packets().single())
        assertTrue(saver.save())

        assertEquals(0, server.live().values.count { "cropId" in it })
    }

    @Test
    fun `an upload the server threw away a week later is all sent again`() = runTest {
        signedIn()
        addKale()
        val packets = SeedRepository(db, garden.crops)
        repeat(MANY) { packets.addPacket(testPacket("Kale")) }
        val saver = saver(this)
        server.savesAllowed = 1
        saver.save()
        server.collections.clear()

        server.savesAllowed = Int.MAX_VALUE
        assertTrue(saver.save())

        assertEquals(MANY, server.live().values.count { "cropId" in it })
    }

    @Test
    fun `a first save cut off partway stays hidden until it is finished`() = runTest {
        signedIn()
        addKale()
        val packets = SeedRepository(db, garden.crops)
        repeat(MANY) { packets.addPacket(testPacket("Kale")) }
        val saver = saver(this)
        server.savesAllowed = 1
        assertFalse(saver.save())
        assertTrue(server.collections.values.none { it.isReady })

        server.savesAllowed = Int.MAX_VALUE
        assertTrue(saver.save())

        assertTrue(server.collections.values.all { it.isReady })
        assertEquals(MANY, server.live().values.count { "cropId" in it })
    }

    @Test
    fun `with no connection it says so and remembers since when`() = runTest {
        signedIn()
        addKale()
        val saver = saver(this)
        server.nextProblem = AccountProblem.Offline

        assertFalse(saver.save())

        assertEquals(SaveStatus.Offline, saver.status.value)
        assertNotNull(account.current().unsavedSince)
        assertEquals(1, savesAsked)
    }

    @Test
    fun `a failed save is tried again without being asked`() = runTest {
        signedIn()
        addKale()
        val saver = saver(this)
        server.nextProblem = AccountProblem.Failed
        saver.save()
        assertEquals(SaveStatus.Failed, saver.status.value)

        advanceTimeBy(31.seconds)
        testScheduler.runCurrent()
        saver.save()

        assertEquals(SaveStatus.Idle, saver.status.value)
    }

    @Test
    fun `another phone taking over signs this one out`() = runTest {
        signedIn()
        addKale()
        auth.isSignedIn = true
        server.nextProblem = AccountProblem.NotActive("Pixel 9")

        saver(this).save()

        assertFalse(account.current().isSignedIn)
        assertEquals("account", account.current().accountId)
        assertFalse(auth.isSignedIn)
    }

    @Test
    fun `a deleted account forgets what was saved and is never made again`() = runTest {
        signedIn()
        addKale()
        val saver = saver(this)
        saver.save()
        db.openHelper.writableDatabase.execSQL("UPDATE beds SET name = 'New'")
        server.nextProblem = AccountProblem.NoAccount

        saver.save()

        assertNull(account.current().accountId)
        assertEquals(emptyList(), db.onlineDao().savedRecords())
        assertEquals(emptyList(), db.onlineDao().collections())
        assertEquals(0, server.activations)
    }

    @Test
    fun `an expired sign-in signs out and keeps the garden`() = runTest {
        signedIn()
        addKale()
        auth.expired = true

        saver(this).save()

        assertFalse(account.current().isSignedIn)
        assertEquals(1, db.recordDao().beds().size)
    }

    @Test
    fun `signed out, nothing is sent`() = runTest {
        addKale()

        assertTrue(saver(this).save())

        assertEquals(emptyList(), server.saves)
    }

    private fun testPacket(crop: String) = PacketDraft(
        cropName = crop,
        variety = null,
        year = currentDate().year,
        amount = SeedAmount.Full,
        seedCount = null,
        source = null,
        notes = null,
    )

    private companion object {
        /** More than one request holds. */
        const val MANY = 600
    }
}
