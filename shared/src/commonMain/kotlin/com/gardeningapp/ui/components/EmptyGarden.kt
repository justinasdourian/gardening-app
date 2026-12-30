package com.gardeningapp.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.garden_filter_clear
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** What a list narrowed to one garden says when it has nothing, with the way back to all of them. */
@Composable
fun EmptyGarden(text: String, onShowAll: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.ExtraExtraLarge),
        verticalArrangement = Arrangement.spacedBy(Spacing.Large),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        OutlinedButton(onClick = onShowAll) { Text(stringResource(Res.string.garden_filter_clear)) }
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyGardenPreview() {
    GardenTheme { EmptyGarden("Nothing grown in Community plot yet", onShowAll = {}) }
}
