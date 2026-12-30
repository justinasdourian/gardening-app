package com.gardeningapp.ui.gardens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.ui.components.CropDrawings
import com.gardeningapp.ui.theme.GardenTheme

private val PlanSide = 56.dp
private val BedOutline = 1.5.dp
private const val DRAWING_SHARE = 0.8f

/** A small plan of a garden's beds and what is growing in them, so she knows it by its shape. Decorative. */
@Composable
fun GardenPlan(summary: GardenSummary, modifier: Modifier = Modifier, side: Dp = PlanSide) {
    val drawings = CropDrawings.get()
    val soil = GardenTheme.colors.soil
    val frame = GardenTheme.colors.bedFrame
    val other = MaterialTheme.colorScheme.surfaceContainer
    val washes = summary.plantings.associate { it.id to (drawings.find(it.cropName, it.variety)?.wash ?: other) }
    val ground = MaterialTheme.colorScheme.background
    Canvas(modifier.size(side).background(ground, RoundedCornerShape(12.dp))) {
        val beds = summary.beds
        if (beds.isEmpty()) return@Canvas
        val left = beds.minOf { it.footprint.left }
        val top = beds.minOf { it.footprint.top }
        val width = beds.maxOf { it.footprint.right } - left
        val height = beds.maxOf { it.footprint.bottom } - top
        val foot = minOf(side.toPx() * DRAWING_SHARE / width, side.toPx() * DRAWING_SHARE / height)
        val origin = Offset((size.width - width * foot) / 2, (size.height - height * foot) / 2)
        val unit = foot / BedArea.UNITS_PER_FOOT
        beds.forEach { bed ->
            val print = bed.footprint
            val corner = origin + Offset((print.left - left) * foot, (print.top - top) * foot)
            val area = Size(print.width * foot, print.height * foot)
            drawRect(soil, corner, area)
            drawRect(frame, corner, area, style = Stroke(BedOutline.toPx()))
            summary.plantings.filter { it.bedId == bed.id && !it.isPlanned }.forEach { planting ->
                val view = BedAreas.toView(planting.area, bed)
                drawRect(
                    washes.getValue(planting.id),
                    corner + Offset(view.left * unit, view.top * unit),
                    Size(view.width * unit, view.height * unit),
                )
            }
        }
    }
}
