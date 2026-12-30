package com.gardeningapp.data.online

import com.gardeningapp.data.entity.OnlineCollectionEntity
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** One test for each row of the sign-in table in the accounts spec. */
@RunWith(RobolectricTestRunner::class)
class AccountSignInTest {
    private val server = FakeAccountServer()
    private val phones = mutableListOf<TestPhone>()

    private fun TestScope.phone(name: String) = TestPhone(name, server, this).also(phones::add)

    @After
    fun closePhones() {
        phones.forEach { it.close() }
    }

    /** A first phone with a bed, signed in and saved. */
    private suspend fun TestScope.savedPhone(): TestPhone {
        val old = phone("old")
        old.addBed()
        old.signIn()
        old.save()
        return old
    }

    private suspend fun TestPhone.assertNotSignedIn() {
        assertNull(account().accountId)
        assertFalse(auth.isSignedIn)
    }

    @Test
    fun `someone new gets an account and is signed in`() = runTest {
        val phone = phone("a")

        assertEquals(SignInOutcome.Created, phone.signIn())

        assertEquals("robin@example.com", phone.account().email)
        assertTrue(phone.account().isSignedIn)
        assertEquals(1, server.activations)
    }

    @Test
    fun `an account with nothing saved is signed in to`() = runTest {
        server.accountId = "account"

        assertEquals(SignInOutcome.SignedIn(), phone("a").signIn())
    }

    @Test
    fun `a new phone gets the account's gardens`() = runTest {
        savedPhone()
        val new = phone("new")

        assertEquals(SignInOutcome.SignedIn(restored = 1), new.signIn())

        assertEquals(listOf("Herbs"), new.bedNames())
        assertEquals("account", new.account().accountId)
    }

    @Test
    fun `a phone with a garden of its own keeps both and renames its own`() = runTest {
        savedPhone()
        val new = phone("new")
        new.addBed("Pots", "Basil")

        val outcome = assertIs<SignInOutcome.SignedIn>(new.signIn())

        assertEquals(listOf(true, false), outcome.added.map { it.isFromAccount }.sortedDescending())
        assertEquals(listOf(false, true), outcome.added.map { it.wasRenamed }.sorted())
        assertEquals(2, new.gardenNames().size)
        assertEquals(listOf("Herbs", "Pots"), new.bedNames())
    }

    @Test
    fun `gardens saved to another account are asked about before anything changes`() = runTest {
        val phone = phone("a")
        phone.addBed()
        phone.db.onlineDao().put(listOf(OnlineCollectionEntity("garden", "garden", "other", 4, null)))

        assertEquals(SignInOutcome.NeedsCopies, phone.signIn())
        phone.accounts.signIn.cancel()

        phone.assertNotSignedIn()
        assertEquals(1, phone.db.onlineDao().collections().size)
        // There is no account for this Google user, so the record Firebase made goes too.
        assertEquals(1, phone.auth.deletedUsers)
    }

    @Test
    fun `copies of another account's gardens get new permanent ids`() = runTest {
        val phone = phone("a")
        phone.addBed()
        phone.signIn()
        phone.save()
        val before = phone.db.recordDao().gardens().map { it.uid }
        phone.accounts.leaving.signOut()
        server.deleteAccount(Caller("token", "a"))
        phone.auth.result = SignIn.Result.Done("sam@example.com")

        assertEquals(SignInOutcome.NeedsCopies, phone.signIn())
        assertEquals(SignInOutcome.Created, phone.accounts.signIn.addCopies())
        phone.save()

        assertEquals(listOf("Herbs"), phone.bedNames())
        assertTrue(phone.db.recordDao().gardens().none { it.uid in before })
    }

    @Test
    fun `an account saved by a newer version asks for an update and changes nothing`() = runTest {
        savedPhone()
        server.collections.values.forEach { it.formatVersion = RecordFormat.VERSION + 1 }
        val new = phone("new")

        assertEquals(SignInOutcome.NeedsUpdate, new.signIn())

        new.assertNotSignedIn()
        assertEquals(1, server.activations)
        assertEquals(emptyList(), new.bedNames())
    }

    @Test
    fun `an account that can't be loaded changes nothing and takes over from no one`() = runTest {
        savedPhone()
        server.isDownloadFailing = true
        val new = phone("new")

        assertEquals(SignInOutcome.LoadFailed, new.signIn())

        new.assertNotSignedIn()
        assertEquals(1, server.activations)
        assertEquals(0, new.auth.deletedUsers)
    }

    @Test
    fun `closing Google's list changes nothing`() = runTest {
        val phone = phone("a")
        phone.auth.result = SignIn.Result.Canceled

        assertEquals(SignInOutcome.Canceled, phone.signIn())

        phone.assertNotSignedIn()
        assertEquals(0, server.activations)
    }

    @Test
    fun `when the account can't be looked up no sign-in record is deleted`() = runTest {
        server.nextProblem = AccountProblem.Offline
        val phone = phone("a")

        assertEquals(SignInOutcome.Failed, phone.signIn())

        phone.assertNotSignedIn()
        assertEquals(0, phone.auth.deletedUsers)
    }
}
