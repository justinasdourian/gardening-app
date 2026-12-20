package com.gardeningapp.ui.bed

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.Constraints
import com.gardeningapp.R
import com.gardeningapp.data.AreaEdge
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.planting.plantingDescription
import java.time.LocalDate
import kotlin.math.roundToInt

/** One inch in bed units: the step of every screen-reader move and resize. */
private const val STEP = 8

/**
 * What a screen reader can do to the selected planting instead of dragging it: move it a step on the bed as drawn, or
 * make it narrower, wider, shorter or longer by a step. Sizes are in bed coordinates, like the size it reads out.
 */
enum class PlantingNudge(@StringRes val labelRes: Int, val isResize: Boolean) {
    MoveUp(R.string.bed_move_up, false),
    MoveDown(R.string.bed_move_down, false),
    MoveLeft(R.string.bed_move_left, false),
    MoveRight(R.string.bed_move_right, false),
    Narrower(R.string.add_bed_narrower, true),
    Wider(R.string.add_bed_wider, true),
    Shorter(R.string.add_bed_shorter, true),
    Longer(R.string.add_bed_longer, true),
    ;

    /** [area] after this step in [bed], held back by the bed's edge and the [others]; unchanged when it can't go. */
    fun applyTo(area: BedArea, bed: Bed, others: List<BedArea>): BedArea {
        val whole = BedArea.bed(bed.rowCount, bed.columnCount)
        val step = when (this) {
            MoveUp -> BedAreas.toBedStep(0, -STEP, bed)
            MoveDown -> BedAreas.toBedStep(0, STEP, bed)
            MoveLeft -> BedAreas.toBedStep(-STEP, 0, bed)
            MoveRight -> BedAreas.toBedStep(STEP, 0, bed)
            else -> null
        }
        if (step != null) return BedAreas.move(area, step.x, step.y, whole, others, reach = 0)
        return when (this) {
            Narrower -> BedAreas.resize(area, AreaEdge.Right, area.right - STEP, whole, others, reach = 0)
            Wider -> BedAreas.resize(area, AreaEdge.Right, area.right + STEP, whole, others, reach = 0)
            Shorter -> BedAreas.resize(area, AreaEdge.Bottom, area.bottom - STEP, whole, others, reach = 0)
            else -> BedAreas.resize(area, AreaEdge.Bottom, area.bottom + STEP, whole, others, reach = 0)
        }
    }
}

/**
 * A planting's invisible node: read aloud with its size, and activated to select it. While [isSelected] it also
 * offers the [PlantingNudge] actions, since its handles are for fingers only.
 */
@Composable
internal fun PlantingNode(
    planting: Planting,
    bed: Bed,
    today: LocalDate,
    viewport: BedViewport,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onNudge: (PlantingNudge) -> Unit,
) {
    val description = plantingDescription(planting, today)
    val view = remember(planting, bed) { BedAreas.toView(planting.area, bed) }
    val labels = PlantingNudge.entries.associateWith { stringResource(it.labelRes) }
    Box(
        modifier = Modifier
            .layout { measurable, _ ->
                val box = viewport.pixelsOf(view)
                val width = box.width.roundToInt().coerceAtLeast(1)
                val height = box.height.roundToInt().coerceAtLeast(1)
                val placeable = measurable.measure(Constraints.fixed(width, height))
                layout(width, height) { placeable.place(box.left.roundToInt(), box.top.roundToInt()) }
            }
            .clearAndSetSemantics {
                contentDescription = description
                onClick {
                    onSelect()
                    true
                }
                if (isSelected) {
                    customActions = labels.map { (nudge, label) ->
                        CustomAccessibilityAction(label) {
                            onNudge(nudge)
                            true
                        }
                    }
                }
            },
    )
}
