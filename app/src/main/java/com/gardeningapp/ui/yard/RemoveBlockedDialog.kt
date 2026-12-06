package com.gardeningapp.ui.yard

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.R
import com.gardeningapp.ui.theme.GardenTheme

/** Says a bed can't be removed until every square with a crop, planned ones included, is cleared. */
@Composable
fun RemoveBlockedDialog(
    bedName: String,
    counts: BedCounts,
    onShowSquares: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(R.string.blocked_title, bedName)) },
        text = { Text(blockedBody(counts)) },
        confirmButton = { TextButton(onClick = onShowSquares) { Text(stringResource(R.string.blocked_show_squares)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
    )
}

/** "3 squares still have a crop, including 1 planned. Clear each one, then remove the bed." */
@Composable
private fun blockedBody(counts: BedCounts): String = if (counts.planned > 0) {
    pluralStringResource(R.plurals.blocked_body_planned, counts.total, counts.total, counts.planned)
} else {
    pluralStringResource(R.plurals.blocked_body, counts.total, counts.total)
}

@Preview
@Composable
private fun RemoveBlockedDialogPreview() {
    GardenTheme {
        RemoveBlockedDialog(
            bedName = "Garlic bed",
            counts = BedCounts(planted = 3, planned = 1),
            onShowSquares = {},
            onDismiss = {},
        )
    }
}
