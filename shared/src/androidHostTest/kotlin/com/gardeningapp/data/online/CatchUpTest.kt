package com.gardeningapp.data.online

import com.gardeningapp.data.currentDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A phone that is behind catches up with her account, which wins. */
@RunWith(RobolectricTestRunner::class)
class CatchUpTest {
    private val server = FakeAccountServer()
    private val phones = mutableListOf<TestPhone>()

    private fun TestScope.phone(name: String) = TestPhone(name, server, this).also(phones::add)

    @After
    fun closePhones() {
        phones.forEach { it.close() }
    }

    /** Two phones with the same saved garden, the second one the one that saves now. */
    private suspend fun TestScope.twoPhones(): Pair<TestPhone, TestPhone> {
        val old = phone("old")
        old.addBed()
        old.addPacket()
        old.signIn()
        old.save()
        val new = phone("new")
        new.signIn()
        return old to new
    }

    private suspend fun TestPhone.bedId() = db.recordDao().beds().single { it.archivedDate == null }.id

    @Test
    fun `the old phone is signed out when it next looks`() = runTest {
        val (old, _) = twoPhones()

        old.open()

        assertFalse(old.account().isSignedIn)
        assertEquals(SignedOut.OtherPhone("new"), old.account().signedOutNotice)
        assertEquals(listOf("Herbs"), old.bedNames())
    }

    @Test
    fun `what was deleted on one phone is deleted on the other`() = runTest {
        val (old, new) = twoPhones()
        new.db.recordDao().delete(new.db.recordDao().packets().single())
        new.save()

        old.signIn()

        assertEquals(emptyList(), old.db.recordDao().packets())
    }

    @Test
    fun `a garden removed on one phone is removed on the other`() = runTest {
        val (old, new) = twoPhones()
        new.garden.gardens.add("Plot")
        new.save()
        old.signIn()
        new.signIn()
        val plot = new.db.recordDao().gardens().single { it.name == "Plot" }.id
        new.garden.gardens.remove(plot, currentDate())
        new.save()

        old.signIn()

        assertEquals(1, old.gardenNames().size)
    }

    @Test
    fun `the old phone keeps what it added and hasn't saved`() = runTest {
        val (old, new) = twoPhones()
        old.addPacket("Basil")

        old.signIn()
        old.save()

        assertEquals(2, old.db.recordDao().packets().size)
        assertEquals(2, server.live().values.count { "cropId" in it })
        new.close()
        phones.remove(new)
    }

    @Test
    fun `when both changed a bed the account's change wins and the phone's is kept aside`() = runTest {
        val (old, new) = twoPhones()
        old.garden.renameBed(old.bedId(), "South")
        new.garden.renameBed(new.bedId(), "North")
        new.save()

        old.signIn()

        assertEquals(listOf("North"), old.bedNames())
        assertTrue(server.leftOut.any { it.contents.toString().contains("South") })
    }

    @Test
    fun `a planting on a spot that was taken is listed and kept online`() = runTest {
        val (old, new) = twoPhones()
        old.plant(old.bedId(), "Beet", left = 96)
        new.plant(new.bedId(), "Chard", left = 96)
        new.save()

        val outcome = old.signIn()

        assertEquals(SignInOutcome.SignedIn(), outcome)
        assertEquals(listOf("Beet"), old.account().leftOut.map { it.cropName })
        assertTrue(server.leftOut.any { it.kind == "planting" })
    }

    @Test
    fun `nothing changes on the phone when what it gives up can't be sent`() = runTest {
        val (old, new) = twoPhones()
        old.garden.renameBed(old.bedId(), "South")
        new.garden.renameBed(new.bedId(), "North")
        new.save()
        server.isLeftOutFailing = true
        // Signed out before signing in, as in the app. Left signed in, it may or may not have noticed it was replaced.
        old.accounts.leaving.signOut()

        old.signIn()

        assertEquals(listOf("South"), old.bedNames())
        assertFalse(old.account().isSignedIn)
    }

    @Test
    fun `opening the app catches up with a change made to the account`() = runTest {
        val phone = phone("a")
        phone.addBed()
        phone.signIn()
        phone.save()
        val garden = server.collections.values.single { it.kind == "garden" }
        val (id, bed) = garden.records.entries.single { it.value.kind == "bed" }.toPair()
        val renamed = JsonObject(requireNotNull(bed.contents) + ("name" to JsonPrimitive("Fixed")))
        garden.records[id] = bed.copy(contents = renamed, change = ++garden.lastChange)

        phone.open()

        assertEquals(listOf("Fixed"), phone.bedNames())
    }

    @Test
    fun `an account deleted elsewhere leaves the garden on the phone, linked to nothing`() = runTest {
        val (old, new) = twoPhones()
        new.accounts.leaving.delete()

        old.signIn()
        old.accounts.leaving.signOut()

        assertEquals(listOf("Herbs"), old.bedNames())
    }

    @Test
    fun `a phone whose account was deleted is told once`() = runTest {
        val phone = phone("a")
        phone.addBed()
        phone.signIn()
        phone.save()
        server.deleteAccount(Caller("token", "a"))

        phone.open()

        assertEquals(SignedOut.AccountDeleted, phone.account().signedOutNotice)
        assertNull(phone.account().accountId)
        assertEquals(emptyList(), phone.db.onlineDao().savedRecords())
        assertEquals(listOf("Herbs"), phone.bedNames())
    }
}
