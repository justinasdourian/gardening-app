package com.gardeningapp.ui.yard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.gardeningapp.data.BedArea
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.planting.form

/** Ground about to change: a new planting's, or a plan's ([planId]) that may be canceled. */
private data class Changing(val bedId: Long, val area: BedArea, val planId: Long?)

/**
 * After a new planting is saved or a plan canceled, brings that ground to the middle of the open map, above the
 * [bottomCover] pixels something covers, so she sees what changed. The form had panned it out of the way.
 */
@Composable
internal fun CenterAfterChange(state: YardUiState, viewport: YardViewport, bottomCover: Float) {
    var changing by remember { mutableStateOf<Changing?>(null) }
    val overlay = state.plantingOverlay
    val form = overlay.form?.takeIf { !it.isEditing }
    val canceling = (overlay as? PlantingOverlay.Clear)?.takeIf { it.isCancelingPlan }
    LaunchedEffect(form?.bedId, form?.area, canceling?.plantingId) {
        if (form != null) changing = Changing(form.bedId, form.area, planId = null)
        canceling?.let { state.plantingById(it.plantingId) }?.let {
            changing = Changing(it.bedId, it.area, planId = it.id)
        }
    }
    val isAsking = overlay.form != null || overlay is PlantingOverlay.Clear
    val isStillThere = changing?.planId?.let { state.plantingById(it) != null } ?: false
    // Areas don't overlap, so a planting on just this ground is the one she saved.
    val isSaved = changing?.let { change ->
        change.planId == null && state.plantings[change.bedId].orEmpty().any { it.area == change.area }
    } ?: false
    LaunchedEffect(changing, isAsking, state.newPlanting != null, isStillThere, isSaved, viewport.size, bottomCover) {
        val change = changing ?: return@LaunchedEffect
        if (isAsking) return@LaunchedEffect
        if (change.planId == null) {
            // The form can close a moment before the outline goes and the planting arrives, in either order. One
            // closed without saving leaves the outline, and waits here until it is saved or forgotten.
            if (state.newPlanting != null) return@LaunchedEffect
            if (!isSaved) return@LaunchedEffect
        } else if ((overlay as? PlantingOverlay.Details)?.plantingId == change.planId) {
            changing = null
            return@LaunchedEffect
        }
        // A canceled plan leaves the map a moment after its dialog does.
        if (isStillThere) return@LaunchedEffect
        val bed = state.bedById(change.bedId) ?: return@LaunchedEffect
        viewport.animateToMiddle(feetOf(bed, change.area), bottomCover)
        changing = null
    }
}
