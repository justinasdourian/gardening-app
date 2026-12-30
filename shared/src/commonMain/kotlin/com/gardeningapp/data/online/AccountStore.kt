package com.gardeningapp.data.online

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * What this phone knows about her account. [accountId] stays after signing out, so signing in again knows where
 * the phone last saved. [unsavedSince] is when its oldest change not yet online was noticed.
 */
data class AccountState(
    val accountId: String? = null,
    val email: String? = null,
    val isSignedIn: Boolean = false,
    val lastSavedAt: Instant? = null,
    val unsavedSince: Instant? = null,
    /** Whether she has been told about changes that have waited a week. */
    val isLongUnsavedShown: Boolean = false,
    /** The first day this version was opened, which is when it first offered an account. */
    val firstOfferDate: LocalDate? = null,
    val isFirstOfferClosed: Boolean = false,
    val isSecondOfferClosed: Boolean = false,
)

/** [AccountState] in [device], which stays out of the phone's backup so a new phone offers an account again. */
class AccountStore(private val device: DataStore<Preferences>) {
    val state: Flow<AccountState> = device.data.map(::read).distinctUntilChanged()

    suspend fun current(): AccountState = state.first()

    suspend fun signedIn(accountId: String, email: String) {
        device.edit {
            if (it[ACCOUNT_ID] != accountId) it.forgetSaving()
            it[ACCOUNT_ID] = accountId
            it[EMAIL] = email
            it[IS_SIGNED_IN] = true
        }
    }

    suspend fun signedOut() {
        device.edit { it[IS_SIGNED_IN] = false }
    }

    /** The account no longer exists. */
    suspend fun forget() {
        device.edit {
            it.remove(ACCOUNT_ID)
            it.remove(EMAIL)
            it[IS_SIGNED_IN] = false
            it.forgetSaving()
        }
    }

    suspend fun pending(since: Instant) {
        device.edit { if (it[UNSAVED_SINCE] == null) it[UNSAVED_SINCE] = since.toString() }
    }

    suspend fun saved(at: Instant?) {
        device.edit {
            if (at != null) it[LAST_SAVED] = at.toString()
            it.remove(UNSAVED_SINCE)
            it.remove(LONG_SHOWN)
        }
    }

    suspend fun markLongUnsavedShown() {
        device.edit { it[LONG_SHOWN] = true }
    }

    suspend fun startOffers(today: LocalDate) {
        device.edit { if (it[FIRST_OFFER] == null) it[FIRST_OFFER] = today.toString() }
    }

    suspend fun closeFirstOffer() {
        device.edit { it[FIRST_CLOSED] = true }
    }

    suspend fun closeSecondOffer() {
        device.edit { it[SECOND_CLOSED] = true }
    }

    private fun MutablePreferences.forgetSaving() {
        remove(LAST_SAVED)
        remove(UNSAVED_SINCE)
        remove(LONG_SHOWN)
    }

    private fun read(saved: Preferences) = AccountState(
        accountId = saved[ACCOUNT_ID],
        email = saved[EMAIL],
        isSignedIn = saved[IS_SIGNED_IN] ?: false,
        lastSavedAt = saved[LAST_SAVED]?.let(Instant::parse),
        unsavedSince = saved[UNSAVED_SINCE]?.let(Instant::parse),
        isLongUnsavedShown = saved[LONG_SHOWN] ?: false,
        firstOfferDate = saved[FIRST_OFFER]?.let(LocalDate::parse),
        isFirstOfferClosed = saved[FIRST_CLOSED] ?: false,
        isSecondOfferClosed = saved[SECOND_CLOSED] ?: false,
    )

    private companion object {
        val ACCOUNT_ID = stringPreferencesKey("account_id")
        val EMAIL = stringPreferencesKey("account_email")
        val IS_SIGNED_IN = booleanPreferencesKey("account_signed_in")
        val LAST_SAVED = stringPreferencesKey("account_last_saved")
        val UNSAVED_SINCE = stringPreferencesKey("account_unsaved_since")
        val LONG_SHOWN = booleanPreferencesKey("account_long_unsaved_shown")
        val FIRST_OFFER = stringPreferencesKey("account_first_offer")
        val FIRST_CLOSED = booleanPreferencesKey("account_first_offer_closed")
        val SECOND_CLOSED = booleanPreferencesKey("account_second_offer_closed")
    }
}
