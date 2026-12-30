package com.gardeningapp.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.account_check_connection
import com.gardeningapp.shared.resources.account_loading_failed
import com.gardeningapp.shared.resources.account_loading_title
import com.gardeningapp.shared.resources.account_not_now
import com.gardeningapp.shared.resources.account_try_again
import com.gardeningapp.shared.resources.account_update
import com.gardeningapp.shared.resources.account_update_title
import com.gardeningapp.shared.resources.account_update_to_load
import com.gardeningapp.shared.resources.cancel
import com.gardeningapp.ui.components.HeirloomMark
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

private val MarkWidth = 120.dp
private val MarkHeight = 110.dp

/** Her account loading, or why it couldn't. Nothing on the phone has changed while this shows. */
@Composable
internal fun AccountLoadingScreen(
    loading: AccountLoading,
    onRetry: () -> Unit,
    onUpdate: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.ExtraExtraLarge)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(Spacing.Large, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Message(loading)
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(Spacing.ExtraLarge),
                verticalArrangement = Arrangement.spacedBy(Spacing.Small),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (loading) {
                    AccountLoading.Loading, AccountLoading.Finishing -> Unit
                    AccountLoading.Failed -> MainButton(stringResource(Res.string.account_try_again), onRetry)
                    AccountLoading.NeedsUpdate -> MainButton(stringResource(Res.string.account_update), onUpdate)
                }
                if (loading != AccountLoading.Finishing) {
                    TextButton(onClick = onCancel) {
                        val isLoading = loading == AccountLoading.Loading
                        Text(stringResource(if (isLoading) Res.string.cancel else Res.string.account_not_now))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Message(loading: AccountLoading) {
    HeirloomMark(Modifier.size(MarkWidth, MarkHeight))
    val title = when (loading) {
        AccountLoading.Loading, AccountLoading.Finishing -> Res.string.account_loading_title
        AccountLoading.Failed -> Res.string.account_loading_failed
        AccountLoading.NeedsUpdate -> Res.string.account_update_title
    }
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        modifier = Modifier.semantics { heading() },
    )
    val line = when (loading) {
        AccountLoading.Loading, AccountLoading.Finishing -> null
        AccountLoading.Failed -> Res.string.account_check_connection
        AccountLoading.NeedsUpdate -> Res.string.account_update_to_load
    }
    if (line == null) {
        LinearProgressIndicator()
    } else {
        Text(stringResource(line), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
    }
}

@Composable
private fun MainButton(text: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(text) }
}

@Preview
@Composable
private fun AccountLoadingScreenPreview() {
    GardenTheme { AccountLoadingScreen(AccountLoading.Failed, onRetry = {}, onUpdate = {}, onCancel = {}) }
}
