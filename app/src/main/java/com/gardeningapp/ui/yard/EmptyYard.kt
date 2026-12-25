package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.yard_empty_action
import com.gardeningapp.shared.resources.yard_empty_body
import com.gardeningapp.shared.resources.yard_empty_title
import com.gardeningapp.ui.components.HeirloomMark
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/** Shown on a new install: a yard with no beds, and the way to add the first one. */
@Composable
fun EmptyYard(onAddBedClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.ExtraLarge, vertical = Spacing.ExtraLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.Medium),
        ) {
            HeirloomMark()
            Text(text = stringResource(Res.string.yard_empty_title), style = MaterialTheme.typography.titleLarge)
            Text(
                text = stringResource(Res.string.yard_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(onClick = onAddBedClick, modifier = Modifier.padding(top = Spacing.Small)) {
                Icon(YardIcons.Add, contentDescription = null, modifier = Modifier.padding(end = Spacing.Small))
                Text(stringResource(Res.string.yard_empty_action))
            }
        }
    }
}

@Preview
@Composable
private fun EmptyYardPreview() {
    GardenTheme { EmptyYard(onAddBedClick = {}) }
}
