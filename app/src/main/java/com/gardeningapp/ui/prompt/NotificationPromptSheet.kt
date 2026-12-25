package com.gardeningapp.ui.prompt

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.notification_permission_body
import com.gardeningapp.shared.resources.notification_permission_no
import com.gardeningapp.shared.resources.notification_permission_title
import com.gardeningapp.shared.resources.notification_permission_yes
import com.gardeningapp.ui.components.GardenSheetProperties
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** "Turn on notifications?" Closing the sheet counts as Not now. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationPromptSheet(onTurnOn: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        properties = GardenSheetProperties,
    ) {
        Content(onTurnOn, onDismiss)
    }
}

@Composable
private fun Content(onTurnOn: () -> Unit, onDismiss: () -> Unit) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.ExtraLarge)
            .padding(bottom = Spacing.ExtraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.Large),
    ) {
        Text(
            text = stringResource(Res.string.notification_permission_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(Res.string.notification_permission_body), style = MaterialTheme.typography.bodyLarge)
        Button(onClick = onTurnOn, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.notification_permission_yes))
        }
        TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(stringResource(Res.string.notification_permission_no))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationPromptContentPreview() {
    GardenTheme { Content(onTurnOn = {}, onDismiss = {}) }
}
