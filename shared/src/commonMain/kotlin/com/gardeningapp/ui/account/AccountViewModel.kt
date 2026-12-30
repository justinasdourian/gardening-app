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
import com.gardeningapp.data.online.AddedGarden
import com.gardeningapp.data.online.DeleteOutcome
import com.gardeningapp.data.online.SaveStatus
import com.gardeningapp.data.online.SignIn
import com.gardeningapp.data.online.SignInOutcome
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.account_created
import com.gardeningapp.shared.resources.account_deleted
import com.gardeningapp.shared.resources.account_gardens_back
import com.gardeningapp.shared.resources.account_signed_in
import com.gardeningapp.shared.resources.account_signed_out
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.gardens.GardenSummary
import com.gardeningapp.ui.gardens.observeGardenSummaries
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlinx.coroutines.Job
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
    private val rename: suspend (gardenId: Long, name: String) -> Unit = { _, _ -> },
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
    private var signingIn: Job? = null

    init {
        if (accounts != null) {
            viewModelScope.launch {
                accounts.saver.phoneReplaced.collect { local.update { it.copy(phoneVersion = it.phoneVersion + 1) } }
            }
            viewModelScope.launch {
                gardens.collect { list -> local.update { it.copy(gardenCount = list.size) } }
            }
        }
    }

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
        run { accounts.signIn.signIn(::showLoading, ::showFinishing) }
    }

    fun addCopies() {
        val accounts = accounts ?: return
        local.update { it.copy(dialog = null) }
        run { accounts.signIn.addCopies(::showLoading, ::showFinishing) }
    }

    /** Stops a sign-in that is loading or asking about copies. */
    fun cancelSignIn() {
        val accounts = accounts ?: return
        if (local.value.loading == AccountLoading.Finishing) return
        signingIn?.cancel()
        local.update { it.copy(isSigningIn = false, loading = null, dialog = null) }
        viewModelScope.launch { accounts.signIn.cancel() }
    }

    fun closeLoading() = local.update { it.copy(loading = null) }

    private fun showLoading() = local.update { it.copy(loading = AccountLoading.Loading) }

    private fun showFinishing() = local.update {
        if (it.loading == null) it else it.copy(loading = AccountLoading.Finishing)
    }

    private fun run(attempt: suspend () -> SignInOutcome) {
        if (local.value.isSigningIn) return
        local.update { it.copy(isSigningIn = true, hasSignInFailed = false) }
        signingIn = viewModelScope.launch { show(attempt()) }
    }

    private suspend fun show(outcome: SignInOutcome) {
        val message = when (outcome) {
            SignInOutcome.Created -> Message(Res.string.account_created)

            is SignInOutcome.SignedIn -> when {
                outcome.restored > 0 ->
                    Message(
                        pluralsRes = Res.plurals.account_gardens_back,
                        args = listOf(outcome.restored),
                        quantity = outcome.restored,
                    )

                outcome.added.isEmpty() -> Message(Res.string.account_signed_in)

                else -> null
            }

            else -> null
        }
        val isDone = outcome is SignInOutcome.Created || outcome is SignInOutcome.SignedIn
        val joined = (outcome as? SignInOutcome.SignedIn)?.added.orEmpty().let { added ->
            if (added.isEmpty()) emptyList() else joinedGardens(added)
        }
        val offer = local.value.offer
        // Settings shows its own message; the first screens lead back to the map.
        val isForSettings = offer == null || offer == AccountOffer.FromSettings
        if (message != null && !isForSettings) notices.value = message
        local.update {
            it.copy(
                isSigningIn = false,
                hasSignInFailed = outcome == SignInOutcome.Failed,
                offer = it.offer.takeUnless { isDone },
                message = message.takeIf { isForSettings },
                joined = joined,
                loading = when (outcome) {
                    SignInOutcome.LoadFailed -> AccountLoading.Failed
                    SignInOutcome.NeedsUpdate -> AccountLoading.NeedsUpdate
                    else -> null
                },
                dialog = AccountDialog.AddCopies.takeIf { outcome == SignInOutcome.NeedsCopies },
            )
        }
    }

    private suspend fun joinedGardens(added: List<AddedGarden>): List<JoinedGarden> {
        val summaries = gardens.first().associateBy { it.garden.id }
        return added.mapNotNull { garden ->
            summaries[garden.gardenId]?.let { JoinedGarden(it, garden.isFromAccount, garden.wasRenamed) }
        }
    }

    /** Closes the sheet of joined gardens, keeping the names she gave them there. */
    fun closeJoined(names: Map<Long, String>) {
        local.update { it.copy(joined = emptyList()) }
        viewModelScope.launch { names.forEach { (id, name) -> rename(id, name) } }
    }

    fun askSignOut() {
        val accounts = accounts ?: return
        viewModelScope.launch {
            val state = accounts.store.current()
            val dialog = AccountDialog.SignOut(state.unsavedSince, isNeverSaved = state.lastSavedAt == null)
            local.update { it.copy(dialog = dialog) }
        }
    }

    fun signOut() {
        val accounts = accounts ?: return
        local.update { it.copy(dialog = null) }
        viewModelScope.launch {
            accounts.leaving.signOut()
            local.update { it.copy(message = Message(Res.string.account_signed_out)) }
        }
    }

    fun askDelete() = local.update { it.copy(dialog = AccountDialog.Delete) }

    fun delete() {
        val accounts = accounts ?: return
        local.update { it.copy(dialog = null) }
        viewModelScope.launch {
            val outcome = accounts.leaving.delete { local.update { it.copy(dialog = AccountDialog.Deleting) } }
            local.update {
                it.copy(
                    dialog = when (outcome) {
                        DeleteOutcome.Failed -> AccountDialog.DeleteFailed
                        DeleteOutcome.WrongAccount -> AccountDialog.WrongAccount
                        DeleteOutcome.Deleted, DeleteOutcome.Canceled -> null
                    },
                    message = Message(Res.string.account_deleted).takeIf { outcome == DeleteOutcome.Deleted },
                )
            }
        }
    }

    fun dismissDialog() = local.update { it.copy(dialog = null) }

    fun dismissSignedOut() {
        val accounts = accounts ?: return
        viewModelScope.launch { accounts.store.dismissSignedOut() }
    }

    fun closeLeftOut() {
        val accounts = accounts ?: return
        viewModelScope.launch { accounts.store.closeLeftOut() }
    }

    /** Each time the app comes back to the front. */
    fun resumed() {
        val accounts = accounts ?: return
        viewModelScope.launch { accounts.opened() }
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
            signedOutNotice = state.signedOutNotice,
            leftOut = state.leftOut,
            updateUrl = accounts?.updateUrl.orEmpty(),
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
                    rename = container.repository.gardens::rename,
                )
            }
        }
    }
}
