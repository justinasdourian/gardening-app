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
import com.gardeningapp.data.Planting
import com.gardeningapp.ui.planting.plantingDescription
import java.time.LocalDate

/** One inch in bed units: the step of every screen-reader resize. */
private const val STEP = 8

/**
 * What a screen reader can do to the selected planting instead of dragging a handle: make it narrower, wider, shorter
 * or longer by a step. Sizes are in bed coordinates, like the size it reads out.
 */
enum class PlantingNudge(@StringRes val labelRes: Int) {
    Narrower(R.string.add_bed_narrower),
    Wider(R.string.add_bed_wider),
    Shorter(R.string.add_bed_shorter),
    Longer(R.string.add_bed_longer),
    ;

    /** [area] after this step in [bed], held back by the bed's edge and the [others]; unchanged when it can't go. */
    fun applyTo(area: BedArea, bed: Bed, others: List<BedArea>): BedArea {
        val whole = BedArea.bed(bed.rowCount, bed.columnCount)
        val (edge, to) = when (this) {
            Narrower -> AreaEdge.Right to area.right - STEP
            Wider -> AreaEdge.Right to area.right + STEP
            Shorter -> AreaEdge.Bottom to area.bottom - STEP
            Longer -> AreaEdge.Bottom to area.bottom + STEP
        }
        return BedAreas.resize(area, edge, to, whole, others, reach = 0)
    }
}

/**
 * A planting's invisible node: read aloud with its size, and activated to select it. While [isSelected] it also
 * offers the [PlantingNudge] actions, since its handles are for fingers only.
 */
@Composable
internal fun PlantingNode(
    planting: Planting,
    today: LocalDate,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onNudge: (PlantingNudge) -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = plantingDescription(planting, today)
    val labels = PlantingNudge.entries.associateWith { stringResource(it.labelRes) }
    Box(
        modifier = modifier.clearAndSetSemantics {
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
