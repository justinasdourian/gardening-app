package com.gardeningapp.data.online

import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.DatabaseTestBase
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.InMemoryPreferences
import com.gardeningapp.data.entity.OnlineCollectionEntity
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AccountSignInTest : DatabaseTestBase() {
    private val server = FakeAccountServer()
    private val auth = FakeSignIn()
    private val account by lazy { AccountStore(InMemoryPreferences()) }

    private fun flow(scope: TestScope) = AccountSignIn(
        db = db,
        auth = auth,
        client = server,
        account = account,
        saver = GardenSaver(
            db = db,
            preferences = preferences,
            records = RecordStore(db, preferences),
            account = account,
            client = server,
            auth = auth,
            phoneId = { "phone" },
            scope = scope.backgroundScope,
            saveLater = {},
        ),
        phoneId = { "phone" },
        phoneModel = { "Pixel 9" },
    )

    private fun accountHolds(lastChange: Long) {
        server.accountId = "account"
        server.collections["garden"] = FakeAccountServer.Kept("garden").also {
            it.isReady = true
            it.lastChange = lastChange
        }
    }

    private suspend fun assertUnchanged() {
        assertNull(account.current().accountId)
        assertEquals(0, server.activations)
        assertFalse(auth.isSignedIn)
    }

    @Test
    fun `someone new gets an account and is signed in`() = runTest {
        assertEquals(SignInOutcome.Created, flow(this).signIn())

        assertEquals("robin@example.com", account.current().email)
        assertTrue(account.current().isSignedIn)
        assertEquals(1, server.activations)
    }

    @Test
    fun `an account with nothing saved is signed in to`() = runTest {
        server.accountId = "account"

        assertEquals(SignInOutcome.SignedIn, flow(this).signIn())
    }

    @Test
    fun `an account this phone is up to date with is signed in to`() = runTest {
        accountHolds(lastChange = 4)
        db.onlineDao().put(listOf(OnlineCollectionEntity("garden", "garden", "account", 4, "2026-05-01T00:00:00Z")))

        assertEquals(SignInOutcome.SignedIn, flow(this).signIn())
    }

    @Test
    fun `an account holding something this phone hasn't is left alone for now`() = runTest {
        accountHolds(lastChange = 4)
        GardenRepository(db, preferences).addBed("Herbs", 4, 4, BedPlacement(0, 0, 0))

        assertEquals(SignInOutcome.Failed, flow(this).signIn())

        assertUnchanged()
        assertEquals(0, auth.deletedUsers)
    }

    @Test
    fun `gardens saved to another account are not put in this one`() = runTest {
        db.onlineDao().put(listOf(OnlineCollectionEntity("garden", "garden", "other", 4, null)))

        assertEquals(SignInOutcome.Failed, flow(this).signIn())

        assertUnchanged()
        // There is no account for this Google user, so the record Firebase made goes too.
        assertEquals(1, auth.deletedUsers)
    }

    @Test
    fun `closing Google's list changes nothing`() = runTest {
        auth.result = SignIn.Result.Canceled

        assertEquals(SignInOutcome.Canceled, flow(this).signIn())

        assertUnchanged()
    }

    @Test
    fun `when the account can't be looked up no sign-in record is deleted`() = runTest {
        server.nextProblem = AccountProblem.Offline

        assertEquals(SignInOutcome.Failed, flow(this).signIn())

        assertUnchanged()
        assertEquals(0, auth.deletedUsers)
    }
}
