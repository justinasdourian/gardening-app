package com.gardeningapp.ui.planting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.cancel_plan_body_none
import com.gardeningapp.shared.resources.cancel_plan_body_reminders
import com.gardeningapp.shared.resources.cancel_plan_confirm
import com.gardeningapp.shared.resources.cancel_plan_keep
import com.gardeningapp.shared.resources.cancel_plan_title
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Clears a planned planting. It never went in the ground, so there is no removal date to ask for:
 * it ends on its planned date. See "Canceling a plan" in docs/decisions/screens.md.
 */
@Composable
fun CancelPlanDialog(
    name: String,
    bedName: String,
    reminderCount: Int,
    errorRes: StringResource?,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(stringResource(Res.string.cancel_plan_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                Text(text = body(name, bedName, reminderCount), color = MaterialTheme.colorScheme.onSurfaceVariant)
                errorRes?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(Res.string.cancel_plan_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text(stringResource(Res.string.cancel_plan_keep)) }
        },
    )
}

@Composable
private fun body(name: String, bedName: String, reminderCount: Int): String = if (reminderCount == 0) {
    stringResource(Res.string.cancel_plan_body_none, name, bedName)
} else {
    pluralStringResource(Res.plurals.cancel_plan_body_reminders, reminderCount, name, bedName, reminderCount)
}

@Preview
@Composable
private fun CancelPlanDialogPreview() {
    GardenTheme {
        CancelPlanDialog("Sugar Snap Pea", "Bed 2", reminderCount = 2, errorRes = null, onConfirm = {}, onCancel = {})
    }
}
