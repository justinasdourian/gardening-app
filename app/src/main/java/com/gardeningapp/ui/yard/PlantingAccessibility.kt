package com.gardeningapp.ui.yard

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import com.gardeningapp.R
import com.gardeningapp.data.AreaEdge
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPoint
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.planting.plantingDescription
import java.time.LocalDate

/** One inch in bed units: the step of every screen-reader move and resize. */
private const val STEP = 8

/**
 * What a screen reader can do to the selected planting instead of dragging it: move it a step as the bed is drawn, or
 * make it narrower, wider, shorter or longer by a step. Sizes are in bed coordinates, like the size it reads out.
 */
enum class PlantingNudge(@StringRes val labelRes: Int) {
    MoveUp(R.string.closeup_move_up),
    MoveDown(R.string.closeup_move_down),
    MoveLeft(R.string.closeup_move_left),
    MoveRight(R.string.closeup_move_right),
    Narrower(R.string.add_bed_narrower),
    Wider(R.string.add_bed_wider),
    Shorter(R.string.add_bed_shorter),
    Longer(R.string.add_bed_longer),
    ;

    val isMove: Boolean get() = this <= MoveRight

    /** [area] after this step in [bed], held back by the bed's edge and the [others]; unchanged when it can't go. */
    fun applyTo(area: BedArea, bed: Bed, others: List<BedArea>): BedArea {
        if (isMove) return moved(area, bed, others)
        val whole = BedArea.bed(bed.rowCount, bed.columnCount)
        val (edge, to) = when (this) {
            Narrower -> AreaEdge.Right to area.right - STEP
            Wider -> AreaEdge.Right to area.right + STEP
            Shorter -> AreaEdge.Bottom to area.bottom - STEP
            Longer -> AreaEdge.Bottom to area.bottom + STEP
            MoveUp, MoveDown, MoveLeft, MoveRight -> error("$this is a move, not a resize")
        }
        return BedAreas.resize(area, edge, to, whole, others, reach = 0)
    }

    /** One step as the bed is drawn, unchanged where it wouldn't fit. */
    private fun moved(area: BedArea, bed: Bed, others: List<BedArea>): BedArea {
        val shown = BedAreas.toView(area, bed)
        val to = when (this) {
            MoveUp -> BedPoint(shown.left, shown.top - STEP)
            MoveDown -> BedPoint(shown.left, shown.top + STEP)
            MoveLeft -> BedPoint(shown.left - STEP, shown.top)
            else -> BedPoint(shown.left + STEP, shown.top)
        }
        val neighbors = others.map { BedAreas.toView(it, bed) }
        val lifted = BedAreas.lift(shown, to, viewBoundsOf(bed), neighbors, reach = 0)
        return lifted?.takeIf { it.fits }?.let { BedAreas.toBed(it.area, bed) } ?: area
    }
}

/**
 * A planting's invisible node: read aloud with its size, and activated to select it. While [isSelected] it also
 * offers the [PlantingNudge] actions and a move to each of [otherBeds], since dragging is for fingers only.
 */
@Composable
internal fun PlantingNode(
    planting: Planting,
    today: LocalDate,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onNudge: (PlantingNudge) -> Unit,
    modifier: Modifier = Modifier,
    otherBeds: List<Bed> = emptyList(),
    onMoveToBed: (bedId: Long) -> Unit = {},
) {
    val description = plantingDescription(planting, today)
    val labels = PlantingNudge.entries.associateWith { stringResource(it.labelRes) }
    val bedLabels = otherBeds.map { it.id to stringResource(R.string.a11y_move_to_bed, it.name) }
    Box(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = description
            onClick {
                onSelect()
                true
            }
            if (isSelected) {
                val steps = labels.map { (nudge, label) ->
                    CustomAccessibilityAction(label) {
                        onNudge(nudge)
                        true
                    }
                }
                val moves = bedLabels.map { (bedId, label) ->
                    CustomAccessibilityAction(label) {
                        onMoveToBed(bedId)
                        true
                    }
                }
                customActions = steps + moves
            }
        },
    )
}
