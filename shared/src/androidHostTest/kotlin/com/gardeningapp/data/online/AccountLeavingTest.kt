package com.gardeningapp.data.online

import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AccountLeavingTest {
    private val server = FakeAccountServer()
    private val phones = mutableListOf<TestPhone>()

    @After
    fun closePhones() {
        phones.forEach { it.close() }
    }

    private suspend fun TestScope.signedInPhone(): TestPhone {
        val phone = TestPhone("a", server, this).also(phones::add)
        phone.addBed()
        phone.signIn()
        phone.save()
        return phone
    }

    @Test
    fun `signing out saves what is left and keeps the garden`() = runTest {
        val phone = signedInPhone()
        phone.addPacket()

        phone.accounts.leaving.signOut()

        assertFalse(phone.account().isSignedIn)
        assertFalse(phone.auth.isSignedIn)
        assertNull(phone.account().signedOutNotice)
        assertEquals(1, server.live().values.count { "cropId" in it })
        assertEquals(listOf("Herbs"), phone.bedNames())
    }

    @Test
    fun `deleting erases the account and keeps the garden`() = runTest {
        val phone = signedInPhone()

        assertEquals(DeleteOutcome.Deleted, phone.accounts.leaving.delete())

        assertNull(server.accountId)
        assertNull(phone.account().accountId)
        assertFalse(phone.account().isUserDeletionPending)
        assertEquals(1, phone.auth.deletedUsers)
        assertEquals(emptyList(), phone.db.onlineDao().collections())
        assertEquals(listOf("Herbs"), phone.bedNames())
    }

    @Test
    fun `closing Google's list or picking another account deletes nothing`() = runTest {
        val phone = signedInPhone()

        phone.auth.confirmation = SignIn.Result.Canceled
        assertEquals(DeleteOutcome.Canceled, phone.accounts.leaving.delete())
        phone.auth.confirmation = SignIn.Result.WrongAccount
        assertEquals(DeleteOutcome.WrongAccount, phone.accounts.leaving.delete())

        assertEquals("account", server.accountId)
        assertTrue(phone.account().isSignedIn)
    }

    @Test
    fun `a delete the server can't do leaves her signed in`() = runTest {
        val phone = signedInPhone()
        server.nextProblem = AccountProblem.Offline

        assertEquals(DeleteOutcome.Failed, phone.accounts.leaving.delete())

        assertTrue(phone.account().isSignedIn)
        assertEquals("account", phone.account().accountId)
    }

    @Test
    fun `a sign-in record that couldn't be removed is removed before anyone signs in`() = runTest {
        val phone = signedInPhone()
        phone.auth.canDeleteUser = false
        phone.accounts.leaving.delete()
        assertTrue(phone.account().isUserDeletionPending)
        assertEquals(SignInOutcome.Failed, phone.signIn())

        phone.auth.canDeleteUser = true
        phone.accounts.opened()

        assertFalse(phone.account().isUserDeletionPending)
        assertEquals(1, phone.auth.deletedUsers)
    }
}
