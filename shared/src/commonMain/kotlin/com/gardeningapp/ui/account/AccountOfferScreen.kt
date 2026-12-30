package com.gardeningapp.ui.account

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_account_picture
import com.gardeningapp.shared.resources.a11y_settings_back
import com.gardeningapp.shared.resources.account_not_now
import com.gardeningapp.shared.resources.account_offer_existing
import com.gardeningapp.shared.resources.account_offer_lost_phone
import com.gardeningapp.shared.resources.account_offer_lost_phone_line
import com.gardeningapp.shared.resources.account_offer_new_phone
import com.gardeningapp.shared.resources.account_offer_new_phone_line
import com.gardeningapp.shared.resources.account_offer_title
import com.gardeningapp.shared.resources.account_privacy_policy
import com.gardeningapp.shared.resources.account_sign_in_failed
import com.gardeningapp.shared.resources.account_signing_in
import com.gardeningapp.shared.resources.app_name
import com.gardeningapp.shared.resources.heirloom_wordmark
import com.gardeningapp.ui.components.ChevronLeft
import com.gardeningapp.ui.components.HeirloomMark
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private const val PRIVACY_URL = "https://heirloomgarden.app/privacy"
private val LinkHeight = 48.dp
private val MarkWidth = 120.dp
private val MarkHeight = 110.dp
private val WordmarkWidth = 153.dp

/**
 * Creates an account or signs in, with one button. From Settings it has Back; as the app opens it has "Not right
 * now" instead.
 */
@Composable
fun AccountOfferScreen(
    state: AccountUiState,
    onSignIn: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFromSettings = state.offer == AccountOffer.FromSettings
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).fillMaxSize()) {
            if (isFromSettings) {
                IconButton(onClick = onClose, modifier = Modifier.padding(start = Spacing.Small)) {
                    Icon(ChevronLeft, contentDescription = stringResource(Res.string.a11y_settings_back))
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.ExtraExtraLarge, vertical = Spacing.Large),
                verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge, Alignment.CenterVertically),
            ) {
                Picture(state, Modifier.align(Alignment.CenterHorizontally))
                Pitch()
            }
            Buttons(state, isFromSettings, onSignIn, onClose)
        }
    }
}

@Composable
private fun Picture(state: AccountUiState, modifier: Modifier = Modifier) {
    val garden = state.picture
    if (garden == null) {
        Brand(modifier)
    } else {
        val description = stringResource(Res.string.a11y_account_picture)
        SavedGardenPicture(garden, modifier.semantics { contentDescription = description })
    }
}

/** The mark over the wordmark, which TalkBack reads as one "Heirloom". */
@Composable
private fun Brand(modifier: Modifier = Modifier) {
    val name = stringResource(Res.string.app_name)
    Column(
        modifier = modifier.clearAndSetSemantics { contentDescription = name },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        HeirloomMark(Modifier.size(MarkWidth, MarkHeight))
        Image(painterResource(Res.drawable.heirloom_wordmark), null, Modifier.width(WordmarkWidth))
    }
}

@Composable
private fun Pitch() {
    val links = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        Text(
            text = stringResource(Res.string.account_offer_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() },
        )
        Reason(
            stringResource(Res.string.account_offer_lost_phone),
            stringResource(Res.string.account_offer_lost_phone_line),
        )
        Reason(
            stringResource(Res.string.account_offer_new_phone),
            stringResource(Res.string.account_offer_new_phone_line),
        )
        TextButton(
            onClick = { links.openUri(PRIVACY_URL) },
            modifier = Modifier.heightIn(min = LinkHeight),
            contentPadding = PaddingValues(),
        ) {
            Text(stringResource(Res.string.account_privacy_policy), fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun Reason(title: String, line: String) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(line, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Buttons(state: AccountUiState, isFromSettings: Boolean, onSignIn: () -> Unit, onClose: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.Medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.Small),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (state.hasSignInFailed) {
            Text(
                text = stringResource(Res.string.account_sign_in_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (state.isSigningIn) {
            SigningIn()
        } else {
            GoogleButton(onClick = onSignIn)
        }
        Text(
            text = stringResource(Res.string.account_offer_existing),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!isFromSettings) {
            TextButton(onClick = onClose) { Text(stringResource(Res.string.account_not_now)) }
        }
    }
}

@Composable
private fun SigningIn() {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.Small),
    ) {
        CircularProgressIndicator()
        Text(stringResource(Res.string.account_signing_in), style = MaterialTheme.typography.titleMedium)
    }
}

@Preview
@Composable
private fun AccountOfferScreenPreview() {
    GardenTheme {
        AccountOfferScreen(AccountUiState(offer = AccountOffer.First), onSignIn = {}, onClose = {})
    }
}
