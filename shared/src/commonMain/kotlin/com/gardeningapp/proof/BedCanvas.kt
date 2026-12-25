package com.gardeningapp.proof

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.math.roundToInt

private val BedSize = 160.dp
private val FrameWidth = 8.dp
private const val MIN_ZOOM = 0.5f
private const val MAX_ZOOM = 4f

/**
 * One bed that pans and pinches. Its state description is the zoom in percent and the pan in pixels, so a
 * test can tell that a gesture arrived.
 */
@Composable
fun BedCanvas(modifier: Modifier = Modifier) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    val soil = GardenTheme.colors.soil
    val frame = GardenTheme.colors.bedFrame
    Canvas(
        modifier
            .clipToBounds()
            .pointerInput(Unit) {
                detectTransformGestures { _, drag, pinch, _ ->
                    zoom = (zoom * pinch).coerceIn(MIN_ZOOM, MAX_ZOOM)
                    pan += drag
                }
            }
            .testTag("bedCanvas")
            .semantics {
                stateDescription = "${(zoom * 100).roundToInt()} ${pan.x.roundToInt()} ${pan.y.roundToInt()}"
            },
    ) {
        val side = BedSize.toPx() * zoom
        val topLeft = center + pan - Offset(side / 2, side / 2)
        drawRect(soil, topLeft, Size(side, side))
        drawRect(frame, topLeft, Size(side, side), style = Stroke(FrameWidth.toPx() * zoom))
    }
}

@Preview
@Composable
private fun BedCanvasPreview() {
    BedCanvas()
}
