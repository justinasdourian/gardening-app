package com.gardeningapp.ui.yard

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.gardeningapp.data.AreaEdge
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPoint

/** The planting whose handles can be dragged: the selected one, or the new one ([plantingId] null). */
internal class ResizeTarget(val plantingId: Long?, val bed: Bed, val area: BedArea, val others: List<BedArea>)

/** A handle being dragged: [area] is the rectangle reached so far, in bed coordinates. */
internal data class AreaDrag(
    val target: ResizeTarget,
    val edge: AreaEdge,
    /** Units kept between the finger and the edge, so the edge doesn't jump to the finger. */
    val grab: Int,
    val area: BedArea,
)

/** Pixel sizes a resize needs: how far a handle reaches, and how close an edge must be to snap. */
internal class ResizeSizes(val handlePx: Float, val magnetPx: Float)

/**
 * Turns a drag from a handle into an [AreaDrag]. The live rectangle is UI state in [drag]; [onResized] hears where it
 * ended, on release.
 */
@Stable
internal class AreaDragSession(
    private val viewport: YardViewport,
    private val sizes: ResizeSizes,
    private val target: () -> ResizeTarget?,
    private val onResized: (ResizeTarget, BedArea) -> Unit,
) {
    var drag: AreaDrag? by mutableStateOf(null)
        private set

    /** Whether [pixel] is on a handle. */
    fun isOnHandle(pixel: Offset): Boolean = handleAt(pixel) != null

    fun start(pixel: Offset) {
        val (held, edge) = handleAt(pixel) ?: return
        val point = viewport.bedPointAt(held.bed, pixel)
        drag = AreaDrag(held, edge, held.area.edgeAt(edge) - point.along(edge), held.area)
    }

    fun update(pixel: Offset) {
        val current = drag ?: return
        val bed = current.target.bed
        val point = viewport.bedPointAt(bed, pixel)
        drag = current.copy(
            area = BedAreas.resize(
                current.target.area,
                current.edge,
                point.along(current.edge) + current.grab,
                BedArea.bed(bed.rowCount, bed.columnCount),
                current.target.others,
                viewport.unitsOf(sizes.magnetPx),
            ),
        )
    }

    fun finish() {
        val ended = drag ?: return
        drag = null
        if (ended.area != ended.target.area) onResized(ended.target, ended.area)
    }

    fun cancel() {
        drag = null
    }

    private fun handleAt(pixel: Offset): Pair<ResizeTarget, AreaEdge>? {
        val held = target() ?: return null
        val viewEdge = BedAreas.handleAt(
            viewport.viewPointAt(held.bed, pixel),
            BedAreas.toView(held.area, held.bed),
            viewport.unitsOf(sizes.handlePx),
        ) ?: return null
        return held to BedAreas.toBedEdge(viewEdge, held.bed)
    }

    private fun BedArea.edgeAt(edge: AreaEdge) = when (edge) {
        AreaEdge.Left -> left
        AreaEdge.Top -> top
        AreaEdge.Right -> right
        AreaEdge.Bottom -> bottom
    }

    private fun BedPoint.along(edge: AreaEdge) = if (edge == AreaEdge.Left || edge == AreaEdge.Right) x else y
}
