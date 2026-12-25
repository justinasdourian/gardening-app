package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import com.gardeningapp.data.Bed
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.bed_add_planting
import com.gardeningapp.shared.resources.bed_open_ground
import com.gardeningapp.shared.resources.yard_edit_bed
import com.gardeningapp.shared.resources.yard_zoom_to_bed
import org.jetbrains.compose.resources.stringResource

/**
 * Screen-reader nodes for the beds: each name, which zooms to its bed and holds to edit it, and, while a foot is big
 * enough to aim at, the bed's open ground, which plants a foot of it.
 */
@Composable
internal fun BedNodes(
    state: YardUiState,
    viewport: YardViewport,
    isCloseUp: Boolean,
    onZoomBed: (Bed) -> Unit,
    onEditBed: (bedId: Long) -> Unit,
    onAddFirstOpen: (bedId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val reach = with(density) { tagReach(bedNameStyle().lineHeight) }
    val minFrame = with(density) { MinFramePadding.toPx() }
    val tagWidthsOf = rememberTagWidths()
    val widths by remember(state.beds, tagWidthsOf, viewport) {
        derivedStateOf { tagWidthsOf(state.beds, viewport.zoom, null) }
    }
    val canPlant = isCloseUp && (
        state.mode is YardMode.Garden || state.mode is YardMode.NewPlanting ||
            state.mode is YardMode.PlantingSelected
        )
    Box(modifier = modifier.fillMaxSize()) {
        for (bed in state.beds) {
            key(bed.id) {
                if (canPlant) {
                    OpenGroundNode(
                        onAdd = { onAddFirstOpen(bed.id) },
                        modifier = Modifier.placedAt {
                            val corner = viewport.cornerOf(bed)
                            Rect(
                                corner.x,
                                corner.y,
                                corner.x + bed.footprint.width * viewport.zoom,
                                corner.y + bed.footprint.height * viewport.zoom,
                            )
                        },
                    )
                }
                BedNameNode(
                    name = bed.name,
                    onZoom = { onZoomBed(bed) },
                    onEdit = { onEditBed(bed.id) },
                    modifier = Modifier.placedAt {
                        val corner = viewport.cornerOf(bed)
                        val bottom = corner.y - framePadding(viewport.zoom, minFrame)
                        Rect(corner.x, bottom - reach, corner.x + widths.getValue(bed.id), bottom)
                    },
                )
            }
        }
    }
}

@Composable
private fun OpenGroundNode(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.bed_open_ground)
    val addLabel = stringResource(Res.string.bed_add_planting)
    Box(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = description
            onClick(addLabel) {
                onAdd()
                true
            }
            customActions = listOf(
                CustomAccessibilityAction(addLabel) {
                    onAdd()
                    true
                },
            )
        },
    )
}

@Composable
private fun BedNameNode(name: String, onZoom: () -> Unit, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    val zoomLabel = stringResource(Res.string.yard_zoom_to_bed, name)
    val editLabel = stringResource(Res.string.yard_edit_bed, name)
    Box(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = zoomLabel
            onClick {
                onZoom()
                true
            }
            onLongClick(editLabel) {
                onEdit()
                true
            }
        },
    )
}
