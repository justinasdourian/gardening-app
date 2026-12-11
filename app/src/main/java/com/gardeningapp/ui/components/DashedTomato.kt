package com.gardeningapp.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme

private val TomatoSize = 88.dp

/** The picture for an empty state: the Heirloom tomato as a planned crop, dashed with its calyx. Decoration only. */
@Composable
fun DashedTomato(modifier: Modifier = Modifier) {
    val art = remember { requireNotNull(CropArt.forName("Tomato")) { "The tomato is one of the drawn crops" } }
    Canvas(modifier = modifier.size(TomatoSize)) {
        drawCrop(art, Offset.Zero, size.width, isPlanned = true, showDetail = true)
    }
}

@Preview(showBackground = true)
@Composable
private fun DashedTomatoPreview() {
    GardenTheme { DashedTomato() }
}
