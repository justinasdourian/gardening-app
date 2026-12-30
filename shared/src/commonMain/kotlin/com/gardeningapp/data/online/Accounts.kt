package com.gardeningapp.data.online

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.gardeningapp.data.GardenDatabase
import com.gardeningapp.data.GardenList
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
    /** Where this copy of the app gets updates: the store it came from, or our website. */
    val updateUrl: String = WEBSITE,
) {
    companion object {
        const val WEBSITE = "https://heirloomgarden.app"
    }
}

/** Her account on this phone: whether she is signed in, saving, signing in and leaving. */
class Accounts(
    platform: AccountPlatform,
    db: GardenDatabase,
    preferences: DataStore<Preferences>,
    devicePreferences: DataStore<Preferences>,
    phoneId: suspend () -> String,
) {
    val availability: SignIn.Availability = platform.auth.availability
    val updateUrl = platform.updateUrl
    val store = AccountStore(devicePreferences)
    private val records = RecordStore(db, preferences)
    private val session = AccountSession(platform.auth, phoneId)
    val saver = GardenSaver(
        db = db,
        preferences = preferences,
        records = records,
        account = store,
        client = platform.client,
        auth = platform.auth,
        phoneId = phoneId,
        scope = platform.scope,
        saveLater = platform.saveLater,
    )
    val signIn = AccountSignIn(
        db = db,
        gardens = GardenList(db, preferences),
        auth = platform.auth,
        client = platform.client,
        account = store,
        saver = saver,
        catchUp = CatchUp(db, records, platform.client, session, store),
        session = session,
        phoneModel = platform.phoneModel,
    )
    val leaving =
        AccountLeaving(db, platform.auth, platform.client, store, saver, session, signIn, platform.scope)

    /** For when the app is opened: finishes anything left over, then catches up and saves. */
    suspend fun opened() {
        if (store.current().isSignedIn) {
            saver.start()
            saver.refresh()
        }
        if (store.current().isUserDeletionPending) signIn.finishDeletion()
    }
}
