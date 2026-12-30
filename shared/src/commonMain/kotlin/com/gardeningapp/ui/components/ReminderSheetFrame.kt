package com.gardeningapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.dismiss
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * The bottom sheet all reminder sheets share: a title with Close, scrolling [content], a [footer] that stays on screen
 * at large text. A [message] gets its own room above the footer, so it covers no button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderSheetFrame(
    title: String,
    subtitle: String?,
    onDismiss: () -> Unit,
    message: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // A tall sheet stops below the status bar, whose icons are white.
        modifier = modifier.statusBarsPadding(),
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        properties = GardenSheetProperties,
    ) {
        // Padded one by one: the message keeps the sheet's full width.
        val sides = Modifier.padding(horizontal = Spacing.ExtraLarge)
        Column(Modifier.padding(bottom = Spacing.Large)) {
            Box(sides) { SheetTitle(title, subtitle, onDismiss) }
            Column(
                modifier = sides
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(top = Spacing.Large),
                verticalArrangement = Arrangement.spacedBy(Spacing.Large),
                content = content,
            )
            Box(Modifier.align(Alignment.CenterHorizontally)) { message() }
            Box(sides) { footer() }
        }
    }
}

@Composable
private fun SheetTitle(title: String, subtitle: String?, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TextButton(onClick = onClose) { Text(stringResource(Res.string.dismiss)) }
    }
}
