package com.gardeningapp.ui.yard

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.full_body
import com.gardeningapp.shared.resources.full_title
import com.gardeningapp.shared.resources.ok
import com.gardeningapp.ui.theme.GardenTheme
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Says the yard holds as many beds as it can. */
@Composable
fun YardFullDialog(onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(stringResource(Res.string.full_title)) },
        text = {
            Text(pluralStringResource(Res.plurals.full_body, GardenRepository.MAX_BEDS, GardenRepository.MAX_BEDS))
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.ok)) } },
    )
}

@Preview
@Composable
private fun YardFullDialogPreview() {
    GardenTheme {
        YardFullDialog(onDismiss = {})
    }
}
