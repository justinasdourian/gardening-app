package com.gardeningapp.data.online

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.gardeningapp.data.GardenDatabase
import kotlinx.coroutines.CoroutineScope

/** What a phone's app brings for accounts. */
class AccountPlatform(
    val auth: SignIn,
    val client: AccountClient,
    /** The phone's name as the server shows it to her other phones, or "" when there's none worth showing. */
    val phoneModel: suspend () -> String,
    /** Asks the phone to save later, in case the app closes or there is no connection. */
    val saveLater: () -> Unit,
    val scope: CoroutineScope,
)

/** Her account on this phone: whether she is signed in, saving, and signing in. */
class Accounts(
    platform: AccountPlatform,
    db: GardenDatabase,
    preferences: DataStore<Preferences>,
    devicePreferences: DataStore<Preferences>,
    phoneId: suspend () -> String,
) {
    val availability: SignIn.Availability = platform.auth.availability
    val store = AccountStore(devicePreferences)
    val saver = GardenSaver(
        db = db,
        preferences = preferences,
        records = RecordStore(db, preferences),
        account = store,
        client = platform.client,
        auth = platform.auth,
        phoneId = phoneId,
        scope = platform.scope,
        saveLater = platform.saveLater,
    )
    private val signInFlow = AccountSignIn(
        db = db,
        auth = platform.auth,
        client = platform.client,
        account = store,
        saver = saver,
        phoneId = phoneId,
        phoneModel = platform.phoneModel,
    )

    suspend fun signIn(): SignInOutcome = signInFlow.signIn()
}
