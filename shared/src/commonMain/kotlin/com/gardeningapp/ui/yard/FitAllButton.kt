package com.gardeningapp.ui.yard

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.yard_fit_all
import com.gardeningapp.ui.theme.GardenTheme
import org.jetbrains.compose.resources.stringResource

/** The map's one button: zooms and pans to show every bed. Pinch and double-tap-and-drag do the rest of zooming. */
@Composable
fun FitAllButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant),
    ) {
        IconButton(onClick = onClick) {
            Icon(YardIcons.FitAll, contentDescription = stringResource(Res.string.yard_fit_all))
        }
    }
}

@Preview
@Composable
private fun FitAllButtonPreview() {
    GardenTheme { FitAllButton(onClick = {}) }
}
