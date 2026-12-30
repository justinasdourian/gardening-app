package com.gardeningapp.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.online.SaveStatus
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.account_dismiss
import com.gardeningapp.shared.resources.account_last_saved
import com.gardeningapp.shared.resources.account_offline
import com.gardeningapp.shared.resources.account_offline_line
import com.gardeningapp.shared.resources.account_save_failed
import com.gardeningapp.shared.resources.account_save_failed_line
import com.gardeningapp.shared.resources.account_try_again
import com.gardeningapp.ui.components.GardenSheetProperties
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Tells her once that changes have waited a week. It offers to try again only when she isn't offline. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnsavedSheet(state: AccountUiState, onTryAgain: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        properties = GardenSheetProperties,
    ) {
        UnsavedContent(state, onTryAgain, onDismiss)
    }
}

@Composable
internal fun UnsavedContent(
    state: AccountUiState,
    onTryAgain: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isOffline = state.status == SaveStatus.Offline
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.Medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
    ) {
        Text(
            text = stringResource(if (isOffline) Res.string.account_offline else Res.string.account_save_failed),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            stringResource(
                if (isOffline) Res.string.account_offline_line else Res.string.account_save_failed_line,
            ),
            style = MaterialTheme.typography.bodyLarge,
        )
        state.lastSavedAt?.let {
            Text(
                stringResource(Res.string.account_last_saved, savedTime(it)),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        if (!isOffline) {
            Button(onClick = onTryAgain, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.account_try_again))
            }
        }
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(stringResource(Res.string.account_dismiss))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun UnsavedSheetPreview() {
    GardenTheme { UnsavedContent(AccountUiState(status = SaveStatus.Failed), onTryAgain = {}, onDismiss = {}) }
}
