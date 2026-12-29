package com.gardeningapp.ui.yard

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gardeningapp.data.BedAreas
import com.gardeningapp.ui.harvests.HarvestCallbacks
import com.gardeningapp.ui.planting.form
import com.gardeningapp.ui.reminders.ReminderCallbacks
import com.gardeningapp.ui.reminders.isHarvestNear
import com.gardeningapp.ui.reminders.plantingRows
import com.gardeningapp.ui.reminders.trayReminder
import com.gardeningapp.ui.theme.Spacing
import com.gardeningapp.ui.timing.TimingCallbacks
import com.gardeningapp.ui.timing.traySuggests

/** Room kept between the planting and the edge of the map or the tray when panning it into view. */
private val PlantingMargin = 16.dp

/** The most of the map a selected planting's card takes on an upright screen. */
private const val CARD_SHARE = 0.6f

/**
 * The tray of the new planting or the selected one, at the bottom of the map. The map pans the planting above the
 * tray, and above the form while it is open. [formTop] is where the form's top is, in screen pixels, once known.
 */
@Composable
internal fun BoxScope.PlantingTrays(
    state: YardUiState,
    viewport: YardViewport,
    callbacks: PlantingMapCallbacks,
    reminderCallbacks: ReminderCallbacks,
    formTop: Float?,
    onHeightChange: (Dp) -> Unit,
    harvestCallbacks: HarvestCallbacks = HarvestCallbacks.None,
    room: MapRoom = MapRoom(),
    messageHeight: Int = 0,
    timingCallbacks: TimingCallbacks = TimingCallbacks.None,
) {
    val new = state.newPlanting
    val selected = state.selected
    val bed = (new?.bedId ?: selected?.bedId)?.let(state::bedById) ?: return
    val area = new?.area ?: selected?.area ?: return
    val density = LocalDensity.current
    var trayHeight by remember { mutableIntStateOf(0) }
    val isFormOpen = state.plantingOverlay.form?.isEditing == false
    val isCarrying = viewport.isCarrying
    var mapTop by remember { mutableFloatStateOf(0f) }
    // Null until the form has been measured, so the map pans once, to the right place.
    val formCover = formTop?.takeIf { isFormOpen }?.let { mapTop + viewport.size.height - it }
    Spacer(Modifier.fillMaxSize().onGloballyPositioned { mapTop = it.positionOnScreen().y })
    LaunchedEffect(
        selected?.id,
        selected?.bedId,
        new,
        isFormOpen,
        formCover,
        // The card grows and shrinks with what it has to say, and the planting must stay clear of it.
        trayHeight,
        viewport.size,
        isCarrying,
    ) {
        if (trayHeight == 0 || isCarrying) return@LaunchedEffect
        val margin = with(density) { PlantingMargin.toPx() }
        if (isFormOpen && formCover == null) return@LaunchedEffect
        val covered = formCover ?: (trayHeight + room.bottom + messageHeight)
        viewport.animateIntoView(viewport.shownPartOf(feetOf(bed, area), margin), covered, margin)
    }
    // A message sits on top of the card, so the planting moves up out from under it too.
    LaunchedEffect(messageHeight) {
        if (messageHeight == 0 || trayHeight == 0 || isCarrying || isFormOpen) return@LaunchedEffect
        val margin = with(density) { PlantingMargin.toPx() }
        val covered = trayHeight + room.bottom + messageHeight
        viewport.animateIntoView(viewport.shownPartOf(feetOf(bed, area), margin), covered, margin)
    }
    val window = LocalWindowInfo.current.containerSize
    // Upright, the card leaves the planting room above it, and scrolls what it says instead of growing past that.
    val maxHeight = if (window.height > window.width) {
        Modifier.heightIn(max = with(density) { (viewport.size.height * CARD_SHARE).toDp() })
    } else {
        Modifier
    }
    val modifier = Modifier
        .align(Alignment.BottomCenter)
        // Measured outside the padding, so the toast and the pan clear the margin too.
        .onSizeChanged {
            trayHeight = it.height
            onHeightChange(with(density) { it.height.toDp() })
        }
        .padding(horizontal = Spacing.Medium, vertical = Spacing.Large)
    if (new != null) {
        NewPlantingTray(
            bedName = bed.name,
            area = BedAreas.toView(new.area, bed),
            onCancelClick = callbacks.onDeselect,
            onNextClick = callbacks.onNext,
            modifier = modifier,
        )
    } else if (selected != null) {
        SelectedPlantingTray(
            planting = selected,
            drawnArea = BedAreas.toView(selected.area, bed),
            today = state.today,
            reminder = trayReminder(selected, state.reminderBook, state.today),
            reminderCallbacks = reminderCallbacks,
            onDetailsClick = callbacks.onDetailsClick,
            onClearClick = callbacks.onClearClick,
            onCloseClick = callbacks.onDeselect,
            modifier = modifier.then(maxHeight),
            harvests = state.harvests[selected.id].orEmpty(),
            isHarvestNear = isHarvestNear(
                selected,
                plantingRows(selected, state.reminderBook, state.today),
                state.today,
            ),
            onLogHarvestClick = { harvestCallbacks.onLog(selected.id) },
            onSuggestClick = { timingCallbacks.onAskFromTray(selected.id) }
                .takeIf { traySuggests(selected, state.reminderBook, state.timing) },
        )
    }
}

/**
 * [rect], in feet, cut to the width already on screen when it is wider than that, so panning to a big planting never
 * jumps sideways away from the part being looked at.
 */
private fun YardViewport.shownPartOf(rect: Rect, margin: Float): Rect {
    val left = toYard(Offset(margin, 0f)).x
    val right = toYard(Offset(size.width - margin, 0f)).x
    if (rect.width <= right - left || rect.right <= left || rect.left >= right) return rect
    return Rect(maxOf(rect.left, left), rect.top, minOf(rect.right, right), rect.bottom)
}
