package com.gardeningapp.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.min

// Dash and gap on the crop grid, so they scale with the icon.
private const val DASH = 3f
private const val GAP = 2.5f
private const val PLANNED_MAX_LINE = 2f
private const val MIN_LINE = 0.1f

private val PlannedDash by lazy { PathEffect.dashPathEffect(floatArrayOf(DASH, GAP)) }

/** What a layer adds to a drawing. Small icons keep only the [Body]. */
enum class CropLayerRole { Body, Detail, Highlight }

/** One path of a crop drawing on its [CropArt.GRID] × [CropArt.GRID] grid, filled, stroked or both. */
class CropLayer(
    val pathData: String,
    val fill: Color?,
    val line: Color,
    val lineWidth: Float,
    val role: CropLayerRole,
) {
    /** Parsed on first draw and kept, because the yard draws each crop many times a frame. */
    val path: Path by lazy { PathParser().parsePathString(pathData).toPath() }

    /** Each separate shape of the path, which a planned crop draws one over the other. */
    val pieces: List<Path> by lazy {
        // Every shape in the drawings starts with an absolute M.
        pathData.split('M').filter(String::isNotBlank).map { PathParser().parsePathString("M$it").toPath() }
    }

    /** False for a patch of color, which has no line. Android would draw a hairline for a near-zero width. */
    val hasLine: Boolean = lineWidth >= MIN_LINE

    val stroke: Stroke by lazy { cropStroke(lineWidth) }

    /** The stroke of a planned crop, dashed like a sketch and never heavy. */
    val plannedStroke: Stroke by lazy { cropStroke(min(lineWidth, PLANNED_MAX_LINE), isDashed = true) }
}

/** The rounded line every crop drawing uses, [width] crop grid units wide. */
internal fun cropStroke(width: Float, isDashed: Boolean = false): Stroke = Stroke(
    width = width,
    cap = StrokeCap.Round,
    join = StrokeJoin.Round,
    pathEffect = if (isDashed) PlannedDash else null,
)
