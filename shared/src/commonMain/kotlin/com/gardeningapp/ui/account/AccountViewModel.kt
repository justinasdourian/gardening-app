package com.gardeningapp.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gardeningapp.AppContainer
import com.gardeningapp.data.currentDate
import com.gardeningapp.data.online.AccountState
import com.gardeningapp.data.online.Accounts
import com.gardeningapp.data.online.SaveStatus
import com.gardeningapp.data.online.SignIn
import com.gardeningapp.data.online.SignInOutcome
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.account_created
import com.gardeningapp.shared.resources.account_signed_in
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.gardens.GardenSummary
import com.gardeningapp.ui.gardens.observeGardenSummaries
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * Accounts, for every screen that mentions them. [accounts] is null where there are none. [notices] shows a message on
 * the map.
 */
class AccountViewModel(
    private val accounts: Accounts?,
    private val gardens: Flow<List<GardenSummary>>,
    private val notices: MutableStateFlow<Message?>,
    private val today: () -> LocalDate = ::currentDate,
    private val clock: Clock = Clock.System,
) : ViewModel() {
    private val local = MutableStateFlow(AccountUiState(isDecided = accounts == null))

    val uiState: StateFlow<AccountUiState> = if (accounts == null) {
        local
    } else {
        combine(local, accounts.store.state, accounts.saver.status, ::merge)
            .stateIn(viewModelScope, SharingStarted.Eagerly, local.value)
    }

    private var isStarted = false

    /** Decides whether the app opens with an offer. Only the first call does anything. */
    fun open(isFromNotification: Boolean) {
        val accounts = accounts ?: return
        if (isStarted) return
        isStarted = true
        viewModelScope.launch {
            val state = accounts.store.current()
            val summaries = gardens.first()
            val hasGoogle = accounts.availability == SignIn.Availability.Available
            val offer = offerDue(state, today(), summaries.any { it.hasHistory }, isFromNotification)
                .takeIf { hasGoogle }
            // The week is counted from the first time this version is opened.
            accounts.store.startOffers(today())
            local.update {
                it.copy(offer = offer, picture = pictureFrom(summaries), isDecided = true)
            }
        }
    }

    fun offerFromSettings() {
        viewModelScope.launch {
            val picture = pictureFrom(gardens.first())
            local.update {
                it.copy(offer = AccountOffer.FromSettings, picture = picture, hasSignInFailed = false)
            }
        }
    }

    /** "Not right now", or Back. */
    fun closeOffer() {
        val accounts = accounts ?: return
        val offer = local.value.offer ?: return
        local.update { it.copy(offer = null, hasSignInFailed = false) }
        viewModelScope.launch {
            when (offer) {
                AccountOffer.First -> accounts.store.closeFirstOffer()
                AccountOffer.Again -> accounts.store.closeSecondOffer()
                AccountOffer.FromSettings -> Unit
            }
        }
    }

    fun signIn() {
        val accounts = accounts ?: return
        if (local.value.isSigningIn) return
        local.update { it.copy(isSigningIn = true, hasSignInFailed = false) }
        viewModelScope.launch {
            val outcome = accounts.signIn()
            val textRes = when (outcome) {
                SignInOutcome.Created -> Res.string.account_created
                SignInOutcome.SignedIn -> Res.string.account_signed_in
                SignInOutcome.Canceled, SignInOutcome.Failed -> null
            }
            val offer = local.value.offer
            val message = textRes?.let { Message(it) }
            // Settings shows its own message; the first screens lead back to the map.
            val isForSettings = offer == null || offer == AccountOffer.FromSettings
            if (message != null && !isForSettings) notices.value = message
            local.update {
                it.copy(
                    isSigningIn = false,
                    hasSignInFailed = outcome == SignInOutcome.Failed,
                    offer = it.offer.takeIf { message == null },
                    message = message.takeIf { isForSettings },
                )
            }
        }
    }

    fun tryAgain() {
        val accounts = accounts ?: return
        viewModelScope.launch { accounts.saver.save() }
    }

    fun dismissUnsaved() {
        val accounts = accounts ?: return
        viewModelScope.launch { accounts.store.markLongUnsavedShown() }
    }

    fun dismissMessage(shown: Message) = local.update {
        if (it.message === shown) it.copy(message = null) else it
    }

    private fun pictureFrom(summaries: List<GardenSummary>) = summaries.firstOrNull { it.beds.isNotEmpty() }

    private fun merge(local: AccountUiState, state: AccountState, status: SaveStatus): AccountUiState {
        val isStopped = status == SaveStatus.Offline || status == SaveStatus.Failed
        val since = state.unsavedSince
        return local.copy(
            isAvailable = true,
            hasPlayServices = accounts?.availability == SignIn.Availability.Available,
            isSignedIn = state.isSignedIn,
            hasAccount = state.accountId != null,
            email = state.email,
            status = status,
            lastSavedAt = state.lastSavedAt,
            isLongUnsaved = isStopped && state.isSignedIn && !state.isLongUnsavedShown &&
                since != null && clock.now() - since >= LONG_UNSAVED,
        )
    }

    companion object {
        private val LONG_UNSAVED = 7.days

        fun factory(container: AppContainer): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AccountViewModel(
                    accounts = container.accounts,
                    gardens = container.repository.observeGardenSummaries(),
                    notices = container.gardenNotices,
                )
            }
        }
    }
}
