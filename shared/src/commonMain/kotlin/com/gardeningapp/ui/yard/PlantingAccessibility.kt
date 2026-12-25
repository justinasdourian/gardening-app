package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import com.gardeningapp.data.AreaEdge
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPoint
import com.gardeningapp.data.Planting
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.a11y_move_to_bed
import com.gardeningapp.shared.resources.add_bed_longer
import com.gardeningapp.shared.resources.add_bed_narrower
import com.gardeningapp.shared.resources.add_bed_shorter
import com.gardeningapp.shared.resources.add_bed_wider
import com.gardeningapp.shared.resources.closeup_move_down
import com.gardeningapp.shared.resources.closeup_move_left
import com.gardeningapp.shared.resources.closeup_move_right
import com.gardeningapp.shared.resources.closeup_move_up
import com.gardeningapp.ui.planting.plantingDescription
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** One inch in bed units: the step of every screen-reader move and resize. */
private const val STEP = 8

/**
 * What a screen reader can do to the selected planting instead of dragging it: move it a step as the bed is drawn, or
 * make it narrower, wider, shorter or longer by a step. Both follow the bed as drawn, like the size it reads out.
 */
enum class PlantingNudge(val labelRes: StringResource) {
    MoveUp(Res.string.closeup_move_up),
    MoveDown(Res.string.closeup_move_down),
    MoveLeft(Res.string.closeup_move_left),
    MoveRight(Res.string.closeup_move_right),
    Narrower(Res.string.add_bed_narrower),
    Wider(Res.string.add_bed_wider),
    Shorter(Res.string.add_bed_shorter),
    Longer(Res.string.add_bed_longer),
    ;

    val isMove: Boolean get() = this <= MoveRight

    /** [area] after this step in [bed], held back by the bed's edge and the [others]; unchanged when it can't go. */
    fun applyTo(area: BedArea, bed: Bed, others: List<BedArea>): BedArea {
        val shown = BedAreas.toView(area, bed)
        val neighbors = others.map { BedAreas.toView(it, bed) }
        val after = if (isMove) moved(shown, bed, neighbors) else resized(shown, bed, neighbors)
        return if (after == shown) area else BedAreas.toBed(after, bed)
    }

    /** One step as the bed is drawn, unchanged where it wouldn't fit. */
    private fun moved(shown: BedArea, bed: Bed, neighbors: List<BedArea>): BedArea {
        val to = when (this) {
            MoveUp -> BedPoint(shown.left, shown.top - STEP)
            MoveDown -> BedPoint(shown.left, shown.top + STEP)
            MoveLeft -> BedPoint(shown.left - STEP, shown.top)
            else -> BedPoint(shown.left + STEP, shown.top)
        }
        val lifted = BedAreas.lift(shown, to, viewBoundsOf(bed), neighbors, reach = 0)
        return lifted?.takeIf { it.fits }?.area ?: shown
    }

    private fun resized(shown: BedArea, bed: Bed, neighbors: List<BedArea>): BedArea {
        val (edge, to) = when (this) {
            Narrower -> AreaEdge.Right to shown.right - STEP
            Wider -> AreaEdge.Right to shown.right + STEP
            Shorter -> AreaEdge.Bottom to shown.bottom - STEP
            Longer -> AreaEdge.Bottom to shown.bottom + STEP
            MoveUp, MoveDown, MoveLeft, MoveRight -> error("$this is a move, not a resize")
        }
        return BedAreas.resize(shown, edge, to, viewBoundsOf(bed), neighbors, reach = 0)
    }
}

/**
 * A planting's invisible node: read aloud with its size, and activated to select it. While [isSelected] it also
 * offers the [PlantingNudge] actions and a move to each of [otherBeds], since dragging is for fingers only.
 */
@Composable
internal fun PlantingNode(
    planting: Planting,
    drawnArea: BedArea,
    today: LocalDate,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onNudge: (PlantingNudge) -> Unit,
    modifier: Modifier = Modifier,
    otherBeds: List<Bed> = emptyList(),
    onMoveToBed: (bedId: Long) -> Unit = {},
) {
    val description = plantingDescription(planting, drawnArea, today)
    val labels = PlantingNudge.entries.associateWith { stringResource(it.labelRes) }
    val bedLabels = otherBeds.map { it.id to stringResource(Res.string.a11y_move_to_bed, it.name) }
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
