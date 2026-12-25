package com.gardeningapp.proof

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.form_save
import com.gardeningapp.shared.resources.notification_permission_title
import com.gardeningapp.shared.resources.notification_permission_yes
import com.gardeningapp.shared.resources.plant_count
import com.gardeningapp.shared.resources.yard_title
import com.gardeningapp.ui.components.CropIcon
import com.gardeningapp.ui.components.toWholeNumber
import com.gardeningapp.ui.theme.GardenTheme
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val Gap = 12.dp
private const val PLANT_COUNT = 1200
private val IconSide = 40.dp

/** Drawings to compare between the phones. Hosta has none, so it gets a letter seal. */
private val Crops = listOf(
    "Tomato" to null,
    "Pepper" to "Jalapeño",
    "Lantana" to null,
    "Zinnia" to null,
    "Hosta" to null,
)

/**
 * Shows that shared text, fonts, colors, drawings, data and gestures work on a phone. Later PRs delete it.
 *
 * @param bedName the saved bed's name, or null before it is saved.
 */
@Composable
fun ProofScreen(bedName: String?, onSave: () -> Unit, onNotify: () -> Unit, modifier: Modifier = Modifier) {
    GardenTheme {
        Surface(modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(Gap), verticalArrangement = Arrangement.spacedBy(Gap)) {
                Text(stringResource(Res.string.yard_title), style = MaterialTheme.typography.headlineLarge)
                Text(pluralStringResource(Res.plurals.plant_count, PLANT_COUNT, PLANT_COUNT.toWholeNumber()))
                Text(bedName.orEmpty())
                Text(stringResource(Res.string.notification_permission_title))
                Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
                    Button(onClick = onSave) { Text(stringResource(Res.string.form_save)) }
                    Button(onClick = onNotify) { Text(stringResource(Res.string.notification_permission_yes)) }
                }
                for (isPlanned in listOf(false, true)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Gap)) {
                        for ((name, variety) in Crops) CropIcon(name, variety, isPlanned, IconSide)
                    }
                }
                BedCanvas(Modifier.fillMaxWidth().weight(1f))
            }
        }
    }
}

@Preview
@Composable
private fun ProofScreenPreview() {
    ProofScreen(bedName = "Back fence", onSave = {}, onNotify = {})
}
