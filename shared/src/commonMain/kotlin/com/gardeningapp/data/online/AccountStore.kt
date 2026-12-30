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
import kotlinx.serialization.json.Json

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
    /** Not yet told to her. */
    val signedOutNotice: SignedOut? = null,
    /** Plantings that didn't fit when catching up, kept until she closes the list. */
    val leftOut: List<LeftOutPlanting> = emptyList(),
    /** Google still holds the sign-in record of an account she deleted. */
    val isUserDeletionPending: Boolean = false,
    /** She asked to delete her account and the server hasn't answered that it's gone. */
    val isDeletionRequested: Boolean = false,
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
            it.remove(DELETION_REQUESTED)
            // Someone with an account is never offered one, even after deleting it.
            it[FIRST_CLOSED] = true
            it[SECOND_CLOSED] = true
            it.remove(SIGNED_OUT)
            it.remove(SIGNED_OUT_MODEL)
        }
    }

    suspend fun signedOut(notice: SignedOut? = null) {
        device.edit {
            it[IS_SIGNED_IN] = false
            when (notice) {
                null -> Unit

                is SignedOut.OtherPhone -> {
                    it[SIGNED_OUT] = OTHER_PHONE
                    it[SIGNED_OUT_MODEL] = notice.model.orEmpty()
                }

                SignedOut.Expired -> it[SIGNED_OUT] = EXPIRED

                SignedOut.AccountDeleted -> it[SIGNED_OUT] = DELETED
            }
        }
    }

    suspend fun dismissSignedOut() {
        device.edit {
            it.remove(SIGNED_OUT)
            it.remove(SIGNED_OUT_MODEL)
        }
    }

    suspend fun addLeftOut(plantings: List<LeftOutPlanting>) {
        if (plantings.isEmpty()) return
        device.edit { it[LEFT_OUT] = Json.encodeToString((leftOut(it) + plantings).distinct()) }
    }

    suspend fun closeLeftOut() {
        device.edit { it.remove(LEFT_OUT) }
    }

    suspend fun setUserDeletionPending(isPending: Boolean) {
        device.edit { it[PENDING_DELETION] = isPending }
    }

    suspend fun setDeletionRequested(isRequested: Boolean) {
        device.edit { it[DELETION_REQUESTED] = isRequested }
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
        signedOutNotice = when (saved[SIGNED_OUT]) {
            OTHER_PHONE -> SignedOut.OtherPhone(saved[SIGNED_OUT_MODEL]?.takeUnless { it.isBlank() })
            EXPIRED -> SignedOut.Expired
            DELETED -> SignedOut.AccountDeleted
            else -> null
        },
        leftOut = leftOut(saved),
        isUserDeletionPending = saved[PENDING_DELETION] ?: false,
        isDeletionRequested = saved[DELETION_REQUESTED] ?: false,
    )

    private fun leftOut(saved: Preferences): List<LeftOutPlanting> =
        saved[LEFT_OUT]?.let { Json.decodeFromString<List<LeftOutPlanting>>(it) }.orEmpty()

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
        val SIGNED_OUT = stringPreferencesKey("account_signed_out")
        val SIGNED_OUT_MODEL = stringPreferencesKey("account_signed_out_model")
        val LEFT_OUT = stringPreferencesKey("account_left_out")
        val PENDING_DELETION = booleanPreferencesKey("account_pending_user_deletion")
        val DELETION_REQUESTED = booleanPreferencesKey("account_deletion_requested")
        const val OTHER_PHONE = "other_phone"
        const val EXPIRED = "expired"
        const val DELETED = "deleted"
    }
}
