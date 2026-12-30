package com.gardeningapp.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.gardeningapp.data.online.SaveStatus
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.account_delete
import com.gardeningapp.shared.resources.account_last_saved
import com.gardeningapp.shared.resources.account_offline
import com.gardeningapp.shared.resources.account_offline_line
import com.gardeningapp.shared.resources.account_save_failed
import com.gardeningapp.shared.resources.account_save_failed_line
import com.gardeningapp.shared.resources.account_saved
import com.gardeningapp.shared.resources.account_saved_when
import com.gardeningapp.shared.resources.account_saving
import com.gardeningapp.shared.resources.account_sign_out
import com.gardeningapp.shared.resources.account_signed_out_line
import com.gardeningapp.shared.resources.account_try_again
import com.gardeningapp.shared.resources.account_update
import com.gardeningapp.shared.resources.account_update_title
import com.gardeningapp.shared.resources.account_update_to_save
import com.gardeningapp.shared.resources.account_with_google
import com.gardeningapp.shared.resources.settings_account
import com.gardeningapp.shared.resources.settings_account_create
import com.gardeningapp.shared.resources.settings_account_line
import com.gardeningapp.shared.resources.settings_account_no_google
import com.gardeningapp.shared.resources.settings_account_sign_in
import com.gardeningapp.ui.account.AccountUiState
import com.gardeningapp.ui.account.GoogleLogo
import com.gardeningapp.ui.account.savedTime
import com.gardeningapp.ui.components.MainOutlinedButton
import com.gardeningapp.ui.components.strokeIcon
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val CheckIcon = strokeIcon("Saved", "M5 12.5l4.5 4.5L19 7.5")

/**
 * The row at the top of Settings. It creates an account until she has one, then shows how saving is going, or signs
 * in when she is signed out.
 */
@Composable
internal fun AccountRow(account: AccountUiState, gardenCount: Int, callbacks: SettingsCallbacks) {
    if (!account.isAvailable) return
    val title = when {
        account.isSignedIn -> Res.string.settings_account
        account.hasAccount -> Res.string.settings_account_sign_in
        else -> Res.string.settings_account_create
    }
    if (!account.hasPlayServices && !account.isSignedIn) {
        TextRow(stringResource(title), stringResource(Res.string.settings_account_no_google))
        return
    }
    val line = when {
        account.isSignedIn -> statusRow(account)

        account.hasAccount ->
            pluralStringResource(Res.plurals.account_signed_out_line, gardenCount.coerceAtLeast(1))

        else -> pluralStringResource(Res.plurals.settings_account_line, gardenCount.coerceAtLeast(1))
    }
    LinkRow(
        title = stringResource(title),
        line = line,
        onClick = when {
            account.isSignedIn -> callbacks.onOpenAccount
            account.hasAccount -> callbacks.onSignIn
            else -> callbacks.onCreateAccount
        },
    )
}

@Composable
private fun statusRow(account: AccountUiState): String = when (account.status) {
    SaveStatus.Idle ->
        account.lastSavedAt
            ?.let { stringResource(Res.string.account_saved_when, savedTime(it)) }
            ?: stringResource(Res.string.account_saved)

    SaveStatus.Saving -> stringResource(Res.string.account_saving)

    SaveStatus.Offline -> stringResource(Res.string.account_offline)

    SaveStatus.Failed -> stringResource(Res.string.account_save_failed)

    SaveStatus.UpdateNeeded -> stringResource(Res.string.account_update_title)
}

/** Her email, how saving is going, and "Try again" once a save has failed. */
@Composable
internal fun AccountPage(account: AccountUiState, callbacks: SettingsCallbacks) {
    Column {
        Column(Modifier.padding(vertical = Spacing.Medium)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(GoogleLogo, contentDescription = null, tint = Color.Unspecified)
                Text(
                    stringResource(Res.string.account_with_google),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                account.email.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(Modifier.padding(Spacing.Large), verticalArrangement = Arrangement.spacedBy(Spacing.ExtraSmall)) {
                StatusText(account)
                if (account.status == SaveStatus.UpdateNeeded) {
                    val links = LocalUriHandler.current
                    MainOutlinedButton(
                        onClick = { links.openUri(account.updateUrl) },
                        modifier = Modifier.padding(top = Spacing.Small),
                    ) {
                        Text(stringResource(Res.string.account_update))
                    }
                }
                if (account.status == SaveStatus.Failed) {
                    MainOutlinedButton(
                        onClick = callbacks.onTryAgain,
                        modifier = Modifier.padding(top = Spacing.Small),
                    ) {
                        Text(stringResource(Res.string.account_try_again))
                    }
                }
            }
        }
        TextButton(onClick = callbacks.onSignOut, modifier = Modifier.padding(top = Spacing.Large)) {
            Text(stringResource(Res.string.account_sign_out), fontWeight = FontWeight.SemiBold)
        }
        TextButton(onClick = callbacks.onDeleteAccount) {
            Text(
                stringResource(Res.string.account_delete),
                color = MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ColumnScope.StatusText(account: AccountUiState) {
    val title = when (account.status) {
        SaveStatus.Idle -> Res.string.account_saved
        SaveStatus.Saving -> Res.string.account_saving
        SaveStatus.Offline -> Res.string.account_offline
        SaveStatus.Failed -> Res.string.account_save_failed
        SaveStatus.UpdateNeeded -> Res.string.account_update_title
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.Small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (account.status == SaveStatus.Idle) {
            Icon(CheckIcon, contentDescription = null, tint = GardenTheme.colors.calyx)
        }
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }
    val line = when (account.status) {
        SaveStatus.Offline -> Res.string.account_offline_line
        SaveStatus.Failed -> Res.string.account_save_failed_line
        SaveStatus.UpdateNeeded -> Res.string.account_update_to_save
        else -> null
    }
    line?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyLarge) }
    account.lastSavedAt?.let {
        Text(
            text = stringResource(Res.string.account_last_saved, savedTime(it)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
