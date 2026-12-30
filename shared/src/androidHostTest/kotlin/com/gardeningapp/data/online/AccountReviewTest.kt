package com.gardeningapp.data.online

import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.entity.HarvestEntity
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A foot, in the eighths of an inch planting areas are measured in. */
private const val FOOT = 96

/** Ways two phones, a closed app or a lost answer could lose a garden or lock her out. */
@RunWith(RobolectricTestRunner::class)
class AccountReviewTest {
    private val server = FakeAccountServer()
    private val phones = mutableListOf<TestPhone>()

    private fun TestScope.phone(name: String, client: AccountClient = server) =
        TestPhone(name, client, this).also(phones::add)

    @After
    fun closePhones() {
        phones.forEach { it.close() }
    }

    private suspend fun TestScope.savedPhone(): TestPhone {
        val old = phone("old")
        old.addBed()
        old.signIn()
        old.save()
        return old
    }

    private suspend fun TestPhone.saveAndReopen() {
        save()
        open()
    }

    private suspend fun TestPhone.gardenId(name: String) = db.recordDao().gardens().single { it.name == name }.id

    private suspend fun TestPhone.bedId(name: String) = db.recordDao().beds().single { it.name == name }.id

    private suspend fun TestPhone.growing() = db.recordDao().plantings().count { it.removedDate == null }

    /** A phone with a garden and a packet like the account's own, signed in for the first time. */
    private suspend fun TestScope.secondPhone(): TestPhone {
        val old = phone("old")
        old.addBed()
        old.addPacket("Tomato")
        old.signIn()
        old.save()
        val new = phone("new")
        new.addBed("Pots", "Basil")
        new.addPacket("Tomato")
        new.signIn()
        return new
    }

    private suspend fun TestPhone.assertHasBoth() {
        assertEquals(listOf("My garden", "My garden 2"), gardenNames())
        assertEquals(listOf("Herbs", "Pots"), bedNames())
        assertEquals(2, growing())
        assertEquals(2, db.recordDao().packets().size)
    }

    @Test
    fun `a second phone's own garden is still there after it saves and reopens`() = runTest {
        val new = secondPhone()

        new.saveAndReopen()

        new.assertHasBoth()
    }

    @Test
    fun `a second phone's own garden survives the app closing before its first save`() = runTest {
        val new = secondPhone()

        new.open()

        new.assertHasBoth()
    }

    /** Both phones have the account's garden, and the old one is signed out and behind. */
    private suspend fun TestScope.behindPhone(): Pair<TestPhone, TestPhone> {
        val old = savedPhone()
        val new = phone("new")
        new.signIn()
        old.accounts.leaving.signOut()
        return old to new
    }

    @Test
    fun `beds both phones added on the same ground are both still there`() = runTest {
        val (old, new) = behindPhone()
        new.addBed("Theirs", "Basil", across = 5)
        new.save()
        old.addBed("Mine", "Chard", across = 5)

        old.signIn()
        old.saveAndReopen()

        assertEquals(listOf("Herbs", "Mine", "Theirs"), old.bedNames())
        assertEquals(3, old.growing())
    }

    @Test
    fun `a new bed in a garden the account removed keeps its history`() = runTest {
        val old = savedPhone()
        old.garden.gardens.add("Plot")
        old.garden.gardens.show(old.gardenId("Plot"))
        old.addBed("Far", "Leek")
        old.save()
        val new = phone("new")
        new.signIn()
        old.accounts.leaving.signOut()
        old.addBed("Late", "Chard", across = 5)
        new.garden.gardens.remove(new.gardenId("Plot"), currentDate())
        new.save()

        old.signIn()
        old.saveAndReopen()

        assertTrue(old.db.recordDao().beds().single { it.name == "Late" }.archivedDate != null)
        assertEquals(3, old.db.recordDao().plantings().size)
    }

    @Test
    fun `a planting left out is still listed when catching up is interrupted`() = runTest {
        val (old, new) = behindPhone()
        new.plant(new.bedId("Herbs"), "Basil", left = FOOT)
        new.save()
        old.plant(old.bedId("Herbs"), "Chard", left = FOOT)
        server.isNextLeftOutReplyLost = true
        assertEquals(SignInOutcome.LoadFailed, old.signIn())

        old.signIn()

        assertEquals(listOf("Chard"), old.account().leftOut.map { it.cropName })
    }

    @Test
    fun `a bed moved into a garden the account deleted stays where the account has it`() = runTest {
        val old = savedPhone()
        old.garden.gardens.add("Plot")
        old.save()
        val new = phone("new")
        new.signIn()
        old.accounts.leaving.signOut()
        old.garden.gardens.moveBed(old.bedId("Herbs"), old.gardenId("Plot"))
        new.garden.gardens.remove(new.gardenId("Plot"), currentDate())
        new.plant(new.bedId("Herbs"), "Basil", left = FOOT)
        new.save()

        old.signIn()
        old.saveAndReopen()

        assertEquals(listOf("Herbs"), old.bedNames())
        assertEquals(2, old.growing())
        assertEquals(2, server.live().values.count { "bedId" in it })
    }

    /**
     * The old phone drags Chard into a new bed in Plot, while the current one moves Chard's bed home and removes Plot.
     * Returns the old phone once it has signed in again.
     */
    private suspend fun TestScope.chardDraggedIntoRemovedGarden(
        isHistoryKept: Boolean,
        isClearedThere: Boolean = false,
    ): TestPhone {
        val old = savedPhone()
        old.garden.gardens.add("Plot")
        old.garden.gardens.show(old.gardenId("Plot"))
        old.addBed("Three", "Chard")
        val chard = old.db.recordDao().plantings().last()
        old.db.recordDao().insert(HarvestEntity(plantingId = chard.id, date = currentDate()))
        if (isHistoryKept) {
            old.addBed("Past", "Leek", across = 10)
            old.garden.clearSquare(old.db.recordDao().plantings().last().id, currentDate(), notes = null)
        }
        old.save()
        val new = phone("new")
        new.signIn()
        old.accounts.leaving.signOut()
        val fresh = old.garden.addBed("Fresh", 4, 4, BedPlacement(5, 0, 0))
        old.garden.changeArea(chard.id, fresh, BedArea(0, 0, FOOT, FOOT))
        if (isClearedThere) old.garden.clearSquare(chard.id, currentDate(), notes = null)
        new.garden.gardens.moveBed(new.bedId("Three"), new.gardenId("My garden"))
        new.garden.gardens.remove(new.gardenId("Plot"), currentDate())
        new.save()

        old.signIn()
        old.saveAndReopen()
        return old
    }

    private suspend fun TestPhone.assertChardGrowsInThree() {
        val chard = db.recordDao().plantings().single { it.bedId == bedId("Three") }
        assertNull(chard.removedDate)
        assertEquals(listOf(chard.id), db.recordDao().harvests().map { it.plantingId })
        assertEquals(1, server.live().values.count { "plantingId" in it && "date" in it })
    }

    @Test
    fun `a crop dragged into a garden since deleted stays where the account has it growing`() = runTest {
        chardDraggedIntoRemovedGarden(isHistoryKept = false).assertChardGrowsInThree()
    }

    @Test
    fun `a crop dragged into a garden since removed isn't ended`() = runTest {
        chardDraggedIntoRemovedGarden(isHistoryKept = true).assertChardGrowsInThree()
    }

    @Test
    fun `a crop cleared after being dragged there keeps its history where the account has it`() = runTest {
        val old = chardDraggedIntoRemovedGarden(isHistoryKept = false, isClearedThere = true)

        val chard = old.db.recordDao().plantings().single { it.bedId == old.bedId("Three") }
        assertTrue(chard.removedDate != null)
        assertEquals(listOf(chard.id), old.db.recordDao().harvests().map { it.plantingId })
    }

    @Test
    fun `a phone whose first upload never finished saves after another phone has`() = runTest {
        val first = phone("a")
        first.addBed()
        first.addPacket()
        server.isCreateFailing = true
        first.signIn()
        assertFalse(first.save())
        first.accounts.leaving.signOut()
        server.isCreateFailing = false
        val second = phone("b")
        second.addPacket("Leek")
        second.signIn()
        second.save()

        assertIs<SignInOutcome.SignedIn>(first.signIn())

        assertTrue(first.save())
        assertEquals(1, server.collections.values.count { it.kind == SEEDS && it.isReady })
    }

    @Test
    fun `an old sign-in is confirmed so the record of a deleted account can go`() = runTest {
        val phone = savedPhone()
        phone.auth.canDeleteUser = false
        phone.accounts.leaving.delete()
        phone.auth.canDeleteUser = true
        phone.auth.needsRecentSignIn = true

        assertEquals(SignInOutcome.Created, phone.signIn())

        assertEquals(1, phone.auth.deletedUsers)
        assertFalse(phone.account().isUserDeletionPending)
    }

    @Test
    fun `a deletion whose answer was lost still removes the sign-in record`() = runTest {
        val phone = savedPhone()
        server.isDeleteReplyLost = true
        assertEquals(DeleteOutcome.Failed, phone.accounts.leaving.delete())

        phone.accounts.opened()

        assertEquals(1, phone.auth.deletedUsers)
        assertNull(phone.account().accountId)
        assertNull(phone.account().signedOutNotice)
    }

    @Test
    fun `an expired sign-in doesn't lock her out after a deletion with no answer`() = runTest {
        val phone = savedPhone()
        server.isDeleteReplyLost = true
        phone.accounts.leaving.delete()
        phone.auth.expired = true

        assertEquals(SignInOutcome.Created, phone.signIn())

        assertEquals(listOf("Herbs"), phone.bedNames())
    }

    /** Two accounts, each its own server, picked by [current]. */
    private class TwoAccounts(var current: AccountClient) : AccountClient by current {
        override suspend fun account(caller: Caller) = current.account(caller)

        override suspend fun activate(caller: Caller, model: String) = current.activate(caller, model)

        override suspend fun createCollection(caller: Caller, id: String, kind: String, formatVersion: Int) =
            current.createCollection(caller, id, kind, formatVersion)

        override suspend fun save(caller: Caller, collections: List<SavingCollection>, records: List<RecordChange>) =
            current.save(caller, collections, records)

        override suspend fun records(caller: Caller, id: String) = current.records(caller, id)

        override suspend fun saveLeftOut(
            caller: Caller,
            collections: List<SavingCollection>,
            records: List<RecordChange>,
        ) = current.saveLeftOut(caller, collections, records)

        override suspend fun deleteAccount(caller: Caller) = current.deleteAccount(caller)
    }

    private suspend fun TestPhone.moveTo(accounts: TwoAccounts, server: FakeAccountServer, email: String) {
        this.accounts.leaving.signOut()
        accounts.current = server
        auth.result = SignIn.Result.Done(email)
        assertEquals(SignInOutcome.NeedsCopies, signIn())
        assertIs<SignInOutcome.SignedIn>(this.accounts.signIn.addCopies()).let { }
    }

    @Test
    fun `copies taken to another account and back lose nothing`() = runTest {
        val second = FakeAccountServer().apply { accountId = "second" }
        val accounts = TwoAccounts(server)
        val phone = phone("a", accounts)
        phone.addBed()
        phone.signIn()
        phone.save()
        phone.moveTo(accounts, second, "sam@example.com")
        phone.save()
        val planting = phone.db.recordDao().plantings().single()
        phone.garden.updateNotes(planting.id, "Sprouted")
        phone.save()

        phone.moveTo(accounts, server, "robin@example.com")
        phone.saveAndReopen()

        assertEquals(listOf("My garden", "My garden 2"), phone.gardenNames())
        assertEquals(listOf("Herbs", "Herbs"), phone.bedNames())
        assertEquals(listOf(null, "Sprouted"), phone.db.recordDao().plantings().map { it.notes }.sortedBy { it })
    }

    @Test
    fun `a fix made online is picked up even after the phone saves something else`() = runTest {
        val phone = savedPhone()
        val garden = server.collections.values.single { it.kind == GARDEN }
        val (id, bed) = garden.records.entries.single { it.value.kind == "bed" }.toPair()
        val fixed = requireNotNull(bed.contents) + ("name" to JsonPrimitive("Fixed"))
        garden.records[id] =
            bed.copy(contents = kotlinx.serialization.json.JsonObject(fixed), change = ++garden.lastChange)
        phone.plant(phone.bedId("Herbs"), "Basil", left = FOOT)
        phone.save()

        phone.open()

        assertEquals(listOf("Fixed"), phone.bedNames())
    }

    @Test
    fun `canceling once the phone has taken over does nothing`() = runTest {
        savedPhone()
        val new = phone("new")
        server.onActivate = { new.accounts.signIn.cancel() }

        assertIs<SignInOutcome.SignedIn>(new.signIn())

        assertTrue(new.auth.isSignedIn)
        assertTrue(new.account().isSignedIn)
    }

    @Test
    fun `the plantings that didn't fit are listed even if the app stops right after they're left out`() = runTest {
        val (old, new) = behindPhone()
        new.plant(new.bedId("Herbs"), "Basil", left = FOOT)
        new.save()
        old.plant(old.bedId("Herbs"), "Chard", left = FOOT)
        old.preferences.isBroken = true

        assertFails { old.signIn() }

        assertEquals(listOf("Chard"), old.account().leftOut.map { it.cropName })
    }

    @Test
    fun `an account deleted elsewhere isn't called another account`() = runTest {
        val phone = savedPhone()
        phone.accounts.leaving.signOut()
        server.deleteAccount(Caller("token", "old"))

        assertEquals(SignInOutcome.Created, phone.signIn())

        assertEquals(listOf("Herbs"), phone.bedNames())
    }
}
