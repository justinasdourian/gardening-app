package com.gardeningapp.ui.yard

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.Planting
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardRect
import com.gardeningapp.ui.theme.GardenColors
import com.gardeningapp.ui.theme.GardenTheme
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * The outline of a bed being added: a dashed rounded rectangle over a faint fill with a move mark in the middle,
 * so it reads as something to drag rather than a placed bed. Plum, or red where it overlaps a bed.
 */
@Composable
internal fun AddingOutline(adding: YardMode.Adding, beds: List<Bed>, viewport: YardViewport) {
    val isBlocked = beds.any { it.footprint.overlaps(adding.footprint) }
    val color = if (isBlocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val footprint = adding.footprint
    Spacer(
        modifier = Modifier.fillMaxSize().drawBehind {
            val zoom = viewport.zoom
            val topLeft = viewport.offset + Offset(footprint.left * zoom, footprint.top * zoom)
            val bedSize = Size(footprint.width * zoom, footprint.height * zoom)
            val width = OutlineStrokeWidth.toPx()
            val dash = floatArrayOf(DASH_ON_FACTOR * width, DASH_OFF_FACTOR * width)
            drawRoundRect(color, topLeft, bedSize, CornerRadius(width * 2), alpha = OUTLINE_FILL_ALPHA)
            drawRoundRect(
                color = color,
                topLeft = topLeft,
                size = bedSize,
                cornerRadius = CornerRadius(width * 2),
                style = Stroke(width, pathEffect = PathEffect.dashPathEffect(dash)),
            )
            drawMoveMark(topLeft + Offset(bedSize.width / 2, bedSize.height / 2), color)
        },
    )
}

private val OutlineStrokeWidth = 3.dp
private val MoveMarkReach = 16.dp

/** How far each side of an arrowhead reaches back and out. Short of half the reach, so neighbors never touch. */
private val MoveMarkHead = 4.5.dp
private val MoveMarkStroke = 2.5.dp

/** Four arrows pointing out from [center], the usual mark for something that can be moved. */
private fun DrawScope.drawMoveMark(center: Offset, color: Color) {
    val reach = MoveMarkReach.toPx()
    val head = MoveMarkHead.toPx()
    val width = MoveMarkStroke.toPx()
    for ((dx, dy) in listOf(1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f)) {
        val tip = center + Offset(dx * reach, dy * reach)
        drawLine(color, center, tip, width, StrokeCap.Round)
        drawLine(color, tip, tip + Offset((-dx + dy) * head, (-dy + dx) * head), width, StrokeCap.Round)
        drawLine(color, tip, tip + Offset((-dx - dy) * head, (-dy - dx) * head), width, StrokeCap.Round)
    }
}

private const val DASH_ON_FACTOR = 3f
private const val DASH_OFF_FACTOR = 2f
private const val OUTLINE_FILL_ALPHA = 0.12f
