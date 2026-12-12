package com.gardeningapp.ui.yard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.ui.theme.GardenTheme

/** Zoom in, zoom out and fit-all buttons, stacked in one rounded panel. */
@Composable
fun ZoomControls(
    canZoomOut: Boolean,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onFitAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant),
    ) {
        // Dividers fill the width they are given, so size the panel to its buttons instead.
        Column(modifier = Modifier.width(IntrinsicSize.Min)) {
            ControlButton(YardIcons.Add, stringResource(R.string.yard_zoom_in), onZoomIn)
            HorizontalDivider()
            ControlButton(YardIcons.Remove, stringResource(R.string.yard_zoom_out), onZoomOut, enabled = canZoomOut)
            HorizontalDivider()
            ControlButton(YardIcons.FitAll, stringResource(R.string.yard_fit_all), onFitAll)
        }
    }
}

@Composable
private fun ControlButton(icon: ImageVector, description: String, onClick: () -> Unit, enabled: Boolean = true) {
    IconButton(onClick = onClick, enabled = enabled) { Icon(icon, contentDescription = description) }
}

/** The main way to add a bed. */
@Composable
fun AddBedButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        icon = { Icon(YardIcons.Add, contentDescription = null) },
        text = { Text(stringResource(R.string.yard_add_bed)) },
    )
}

@Preview
@Composable
private fun YardControlsPreview() {
    GardenTheme {
        Column {
            ZoomControls(canZoomOut = true, onZoomIn = {}, onZoomOut = {}, onFitAll = {})
            AddBedButton(onClick = {})
        }
    }
}
