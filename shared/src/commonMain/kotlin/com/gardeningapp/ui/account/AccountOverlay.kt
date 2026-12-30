package com.gardeningapp.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import com.gardeningapp.ui.components.fullScreenDialogProperties

/** The account screens that open over the whole app: the offer, and the week-unsaved sheet. */
@Composable
fun AccountOverlay(state: AccountUiState, viewModel: AccountViewModel, modifier: Modifier = Modifier) {
    if (state.offer != null) {
        Dialog(onDismissRequest = viewModel::closeOffer, properties = fullScreenDialogProperties()) {
            AccountOfferScreen(state, onSignIn = viewModel::signIn, onClose = viewModel::closeOffer, modifier)
        }
    } else if (state.isLongUnsaved) {
        UnsavedSheet(
            state = state,
            onTryAgain = {
                viewModel.dismissUnsaved()
                viewModel.tryAgain()
            },
            onDismiss = viewModel::dismissUnsaved,
        )
    }
}
