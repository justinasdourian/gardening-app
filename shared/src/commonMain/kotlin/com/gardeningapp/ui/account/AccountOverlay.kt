package com.gardeningapp.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.window.Dialog
import com.gardeningapp.ui.components.fullScreenDialogProperties

/** The account screens, sheets and dialogs that open over the whole app. */
@Composable
fun AccountOverlay(state: AccountUiState, viewModel: AccountViewModel, modifier: Modifier = Modifier) {
    val links = LocalUriHandler.current
    val loading = state.loading
    if (loading != null) {
        val isLoading = loading == AccountLoading.Loading || loading == AccountLoading.Finishing
        val onCancel = if (isLoading) viewModel::cancelSignIn else viewModel::closeLoading
        Dialog(onDismissRequest = onCancel, properties = fullScreenDialogProperties()) {
            AccountLoadingScreen(
                loading = loading,
                onRetry = {
                    viewModel.closeLoading()
                    viewModel.signIn()
                },
                onUpdate = { links.openUri(state.updateUrl) },
                onCancel = onCancel,
                modifier = modifier,
            )
        }
    } else if (state.offer != null) {
        Dialog(onDismissRequest = viewModel::closeOffer, properties = fullScreenDialogProperties()) {
            AccountOfferScreen(state, onSignIn = viewModel::signIn, onClose = viewModel::closeOffer, modifier)
        }
    } else {
        Sheets(
            state = state,
            callbacks = SheetCallbacks(
                onJoinedDone = viewModel::closeJoined,
                onLeftOutClose = viewModel::closeLeftOut,
                onSignedOutDismiss = viewModel::dismissSignedOut,
                onSignIn = {
                    viewModel.dismissSignedOut()
                    viewModel.signIn()
                },
                onUnsavedDismiss = viewModel::dismissUnsaved,
                onTryAgain = {
                    viewModel.dismissUnsaved()
                    viewModel.tryAgain()
                },
            ),
            modifier = modifier,
        )
    }
    state.dialog?.let {
        AccountDialogs(
            dialog = it,
            email = state.email.orEmpty(),
            gardenCount = state.gardenCount,
            callbacks = AccountDialogCallbacks(
                onAddCopies = viewModel::addCopies,
                onCancelSignIn = viewModel::cancelSignIn,
                onSignOut = viewModel::signOut,
                onDelete = viewModel::delete,
                onDismiss = viewModel::dismissDialog,
            ),
        )
    }
}

private data class SheetCallbacks(
    val onJoinedDone: (Map<Long, String>) -> Unit,
    val onLeftOutClose: () -> Unit,
    val onSignedOutDismiss: () -> Unit,
    val onSignIn: () -> Unit,
    val onUnsavedDismiss: () -> Unit,
    val onTryAgain: () -> Unit,
)

/** One sheet at a time, the one that has waited on her longest first. */
@Composable
private fun Sheets(state: AccountUiState, callbacks: SheetCallbacks, modifier: Modifier = Modifier) {
    val notice = state.signedOutNotice
    when {
        state.joined.isNotEmpty() -> AccountSheet(onDismiss = { callbacks.onJoinedDone(emptyMap()) }, modifier) {
            JoinedGardensContent(state.joined, onDone = callbacks.onJoinedDone)
        }

        state.leftOut.isNotEmpty() -> AccountSheet(onDismiss = callbacks.onLeftOutClose, modifier) {
            LeftOutContent(state.leftOut, onClose = callbacks.onLeftOutClose)
        }

        notice != null && !state.isSignedIn -> AccountSheet(onDismiss = callbacks.onSignedOutDismiss, modifier) {
            SignedOutContent(
                notice = notice,
                gardenCount = state.gardenCount,
                onSignIn = callbacks.onSignIn,
                onDismiss = callbacks.onSignedOutDismiss,
            )
        }

        state.isLongUnsaved -> UnsavedSheet(state, callbacks.onTryAgain, callbacks.onUnsavedDismiss)
    }
}
