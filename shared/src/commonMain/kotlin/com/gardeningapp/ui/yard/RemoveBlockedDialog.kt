package com.gardeningapp.ui.yard

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.blocked_body
import com.gardeningapp.shared.resources.blocked_body_planned
import com.gardeningapp.shared.resources.blocked_show_plantings
import com.gardeningapp.shared.resources.blocked_title
import com.gardeningapp.shared.resources.ok
import com.gardeningapp.ui.theme.GardenTheme
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Says a bed can't be removed until every planting, planned ones included, is cleared. */
@Composable
fun RemoveBlockedDialog(
    bedName: String,
    counts: BedCounts,
    onShowPlantings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(Res.string.blocked_title, bedName)) },
        text = { Text(blockedBody(counts)) },
        confirmButton = {
            TextButton(onClick = onShowPlantings) { Text(stringResource(Res.string.blocked_show_plantings)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.ok)) } },
    )
}

/** "3 plantings still have something growing, including 1 planned. Clear each one, then remove the bed." */
@Composable
private fun blockedBody(counts: BedCounts): String = if (counts.planned > 0) {
    pluralStringResource(Res.plurals.blocked_body_planned, counts.total, counts.total, counts.planned)
} else {
    pluralStringResource(Res.plurals.blocked_body, counts.total, counts.total)
}

@Preview
@Composable
private fun RemoveBlockedDialogPreview() {
    GardenTheme {
        RemoveBlockedDialog(
            bedName = "Garlic bed",
            counts = BedCounts(planted = 3, planned = 1),
            onShowPlantings = {},
            onDismiss = {},
        )
    }
}
