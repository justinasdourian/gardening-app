package com.gardeningapp.ui.yard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.components.MessageHost
import com.gardeningapp.ui.harvests.AnimationAnchor
import com.gardeningapp.ui.harvests.HarvestAnimation
import com.gardeningapp.ui.harvests.HarvestAnimationLayer
import com.gardeningapp.ui.harvests.HarvestCallbacks
import com.gardeningapp.ui.harvests.HarvestOverlay
import com.gardeningapp.ui.harvests.HarvestSheet
import com.gardeningapp.ui.harvests.endOnTouch
import com.gardeningapp.ui.planting.PlantingCallbacks
import com.gardeningapp.ui.planting.PlantingOverlay
import com.gardeningapp.ui.planting.PlantingSheets
import com.gardeningapp.ui.reminders.ReminderCallbacks
import com.gardeningapp.ui.reminders.ReminderOverlay
import com.gardeningapp.ui.reminders.ReminderSheet
import com.gardeningapp.ui.theme.GardenTheme
import com.gardeningapp.ui.theme.Spacing
import com.gardeningapp.ui.todo.NextReminder
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

private val EmptyYardSideMargin = 32.dp
private val FitAllButtonWidth = 48.dp

/** Room kept between the new bed's outline and the edge of the map or the panel when panning it into view. */
private val OutlineMargin = 16.dp

/** The home screen: the yard map, its controls, and whichever sheet or dialog [YardUiState] calls for.
 * While [YardUiState.isWelcoming] the header gives way to the first-launch welcome, which plays per [welcomeStart]. */
@Composable
fun YardScreen(
    state: YardUiState,
    onMessageDismiss: (Message) -> Unit,
    editCallbacks: BedEditCallbacks,
    plantingCallbacks: PlantingMapCallbacks,
    overlayCallbacks: YardOverlayCallbacks,
    sheetCallbacks: PlantingCallbacks,
    modifier: Modifier = Modifier,
    welcomeStart: WelcomeStart = WelcomeStart.ShowEnd,
    reminderCallbacks: ReminderCallbacks = ReminderCallbacks.None,
    onUndo: (Message) -> Unit = {},
    onOpenTodo: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    harvestCallbacks: HarvestCallbacks = HarvestCallbacks.None,
    onAnimationFinish: (Long) -> Unit = {},
) {
    val anchor = remember { AnimationAnchor() }
    val detailsAnchor = remember { AnimationAnchor() }
    val viewport = rememberSaveable(saver = YardViewport.Saver) { YardViewport() }
    // Only the sheet or screen on top shows the message.
    val hasHarvestSheet = state.harvestSheet != HarvestSheet.None
    val hasReminderSheet = state.reminderSheet != ReminderSheet.None || hasHarvestSheet
    val isDetailsOpen = state.plantingOverlay is PlantingOverlay.Details
    val messageHost: @Composable (Boolean, Modifier) -> Unit = { isOnTop, hostModifier ->
        MessageHost(
            message = state.message.takeIf { isOnTop },
            today = state.today,
            onDismiss = onMessageDismiss,
            onUndo = onUndo,
            modifier = with(if (isDetailsOpen) detailsAnchor else anchor) { hostModifier.marksMessage() },
        )
    }
    // The details cover the map, so it plays over them instead.
    val mapAnimation = state.animation.takeUnless { isDetailsOpen }
    var trayHeight by remember { mutableStateOf(0.dp) }
    var formTop by remember { mutableStateOf<Float?>(null) }
    val next = nextReminderFor(state)
    var barHeight by remember { mutableStateOf(0.dp) }
    val barRoom = if (next == null) 0.dp else barHeight
    BackHandler(enabled = state.selected != null || state.newPlanting != null) { plantingCallbacks.onDeselect() }
    Scaffold(
        modifier = modifier.endOnTouch(state.animation, onAnimationFinish),
        containerColor = MaterialTheme.colorScheme.background,
        // The header runs under the status bar and keeps its own text clear of it.
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(WindowInsets.statusBars),
        snackbarHost = {
            val padding = snackbarPadding(state, trayHeight, barRoom)
            messageHost(!hasReminderSheet && !isDetailsOpen, Modifier.padding(padding))
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!state.isWelcoming) {
                YardHeader(
                    state,
                    onDoneClick = editCallbacks.onFinishEditing,
                    onSettingsClick = onOpenSettings,
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                YardMap(
                    state = state,
                    viewport = viewport,
                    editCallbacks = editCallbacks,
                    plantingCallbacks = plantingCallbacks,
                )
                MapOverlays(state, viewport, editCallbacks, welcomeStart, barRoom) { trayHeight = it }
                HarvestAnimationLayer(
                    animation = mapAnimation,
                    anchor = anchor,
                    onFinish = onAnimationFinish,
                    originIn = { state.originOf(mapAnimation, viewport, it) },
                )
                next?.let { BottomBar(it, state.today, onOpenTodo) { height -> barHeight = height } }
                PlantingTrays(
                    state = state,
                    viewport = viewport,
                    callbacks = plantingCallbacks,
                    reminderCallbacks = reminderCallbacks,
                    formTop = formTop,
                    onHeightChange = { trayHeight = it },
                    harvestCallbacks = harvestCallbacks,
                )
            }
        }
        // Sheets and dialogs open in their own windows, so where they sit in the tree doesn't matter.
        YardOverlay(state = state, callbacks = overlayCallbacks)
        PlantingSheets(
            overlay = state.plantingOverlay,
            plantingById = state::plantingById,
            bedById = state::bedById,
            packets = state.packets,
            book = state.reminderBook,
            today = state.today,
            callbacks = sheetCallbacks,
            reminderCallbacks = reminderCallbacks,
            message = { messageHost(!hasReminderSheet, Modifier) },
            onFormTopChange = { formTop = it },
            harvests = state.harvests,
            harvestCallbacks = harvestCallbacks,
            detailsAnimation = {
                HarvestAnimationLayer(
                    animation = state.animation,
                    anchor = detailsAnchor,
                    onFinish = onAnimationFinish,
                    modifier = Modifier.matchParentSize(),
                )
            },
            detailsModifier = Modifier.endOnTouch(state.animation, onAnimationFinish),
        )
        ReminderOverlay(
            sheet = state.reminderSheet,
            book = state.reminderBook,
            plantingById = state::plantingById,
            bedById = state::bedById,
            today = state.today,
            callbacks = reminderCallbacks,
            message = { messageHost(!hasHarvestSheet, Modifier) },
        )
        val harvestPlanting = (state.harvestSheet as? HarvestSheet.Open)?.let { state.plantingById(it.form.plantingId) }
        HarvestOverlay(
            sheet = state.harvestSheet,
            planting = harvestPlanting,
            bedName = harvestPlanting?.let { state.bedById(it.bedId) }?.name.orEmpty(),
            harvests = harvestPlanting?.let { state.harvests[it.id] }.orEmpty(),
            today = state.today,
            callbacks = harvestCallbacks,
            message = { messageHost(true, Modifier) },
        )
    }
}

/** The animation's planting on the map, in the map's pixels, or null when it isn't on screen. */
private fun YardUiState.originOf(animation: HarvestAnimation?, viewport: YardViewport, size: Size): Offset? {
    if (animation == null) return null
    val bed = bedById(animation.bedId) ?: return null
    return viewport.pixelsOf(bed, animation.area).center
        .takeIf { it.x in 0f..size.width && it.y in 0f..size.height }
}

/** What floats over the map: the empty-yard invitation, the fit button, the edit tray or the add-a-bed panel. */
@Composable
private fun BoxScope.MapOverlays(
    state: YardUiState,
    viewport: YardViewport,
    editCallbacks: BedEditCallbacks,
    welcomeStart: WelcomeStart,
    barHeight: Dp,
    onTrayHeightChange: (Dp) -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val editingBed = state.editingBed
    state.highlightedBed?.let { bed ->
        HighlightOverlay(bed, remaining = state.cropCount(bed.id), viewport, editCallbacks)
    }
    val addFromMiddle = { editCallbacks.onStartAdding(viewport.centerCell()) }
    state.adding?.let { AddingPanel(state, it, viewport, editCallbacks, onTrayHeightChange) }
    when {
        state.adding != null -> Unit

        state.isWelcoming && state.beds.isEmpty() -> WelcomeYard(welcomeStart, addFromMiddle)

        state.isLoaded && state.beds.isEmpty() -> EmptyYard(
            onAddBedClick = addFromMiddle,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = EmptyYardSideMargin),
        )

        editingBed != null -> BedEditTray(
            bed = editingBed,
            counts = state.countsFor(editingBed),
            onRotateClick = editCallbacks.onRotate,
            onRenameClick = editCallbacks.onRename,
            onRemoveClick = editCallbacks.onRemove,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                // Measured outside the padding, so the toast clears the margin too.
                .onSizeChanged { onTrayHeightChange(with(density) { it.height.toDp() }) }
                .padding(horizontal = Spacing.Medium, vertical = Spacing.Large),
        )

        state.beds.isNotEmpty() && !state.isTrayOpen -> FitAllButton(
            onClick = {
                state.beds.bounds()?.let {
                    scope.launch { viewport.animateToFit(it, YardViewport.FIT_ALL_MARGIN_FEET) }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = Spacing.Large, bottom = Spacing.Large + barHeight),
        )
    }
}

/** The next reminder along the bottom of the map. Its height keeps the toast and the fit button above it. */
@Composable
private fun BoxScope.BottomBar(
    next: NextReminder,
    today: LocalDate,
    onClick: () -> Unit,
    onHeightChange: (Dp) -> Unit,
) {
    val density = LocalDensity.current
    NextReminderBar(
        next = next,
        today = today,
        onClick = onClick,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            // Measured outside the padding, so what sits above clears the margin too.
            .onSizeChanged { onHeightChange(with(density) { it.height.toDp() }) }
            .padding(horizontal = Spacing.Medium, vertical = Spacing.Medium),
    )
}

/**
 * The add-a-bed panel at the bottom of the map. It is part of the map, not a sheet, so drags above it still
 * reach the map. Opening it and resizing the outline pan the outline above the panel if it would be hidden.
 */
@Composable
private fun BoxScope.AddingPanel(
    state: YardUiState,
    adding: YardMode.Adding,
    viewport: YardViewport,
    editCallbacks: BedEditCallbacks,
    onHeightChange: (Dp) -> Unit,
) {
    val density = LocalDensity.current
    var panelHeight by remember { mutableIntStateOf(0) }
    BackHandler(onBack = editCallbacks.onCancelAdding)
    LaunchedEffect(adding.rowCount, adding.columnCount, panelHeight > 0) {
        if (panelHeight > 0) {
            val margin = with(density) { OutlineMargin.toPx() }
            viewport.animateIntoView(adding.footprint, bottomInset = panelHeight + margin, margin = margin)
        }
    }
    AddBedPanel(
        adding = adding,
        canAdd = state.canAddBedHere,
        onSizeChange = editCallbacks.onResizeAdding,
        onConfirm = editCallbacks.onConfirmAdding,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .onSizeChanged {
                panelHeight = it.height
                onHeightChange(with(density) { it.height.toDp() })
            }
            .padding(horizontal = Spacing.Medium, vertical = Spacing.Large),
    )
}

/** Keeps the toast above the edit tray or add-a-bed panel and beside the fit button so it covers neither. */
private fun snackbarPadding(state: YardUiState, trayHeight: Dp, barHeight: Dp): PaddingValues {
    val hasPanel = state.isTrayOpen || state.adding != null
    val hasFitAllButton = !hasPanel && state.beds.isNotEmpty()
    return PaddingValues(
        end = if (hasFitAllButton) FitAllButtonWidth + Spacing.Large else 0.dp,
        bottom = if (hasPanel) trayHeight else barHeight,
    )
}

/** The banner for a bed whose crops are outlined, and the zoom that frames the bed the moment it appears. */
@Composable
private fun BoxScope.HighlightOverlay(
    bed: Bed,
    remaining: Int,
    viewport: YardViewport,
    editCallbacks: BedEditCallbacks,
) {
    LaunchedEffect(bed.id) { viewport.animateToFit(bed.footprint) }
    HighlightBanner(
        bedName = bed.name,
        remaining = remaining,
        onRemoveClick = editCallbacks.onRemove,
        onDismissClick = editCallbacks.onStopHighlighting,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .padding(horizontal = Spacing.Medium, vertical = Spacing.Small),
    )
}

@Preview
@Composable
private fun YardScreenPreview() {
    GardenTheme {
        YardScreen(
            state = YardPreviewData.state,
            onMessageDismiss = {},
            editCallbacks = BedEditCallbacks.None,
            plantingCallbacks = PlantingMapCallbacks.None,
            overlayCallbacks = YardOverlayCallbacks.None,
            sheetCallbacks = PlantingCallbacks.None,
        )
    }
}

@Preview
@Composable
private fun EditingYardScreenPreview() {
    GardenTheme {
        YardScreen(
            state = YardPreviewData.state.copy(mode = YardMode.Editing(bedId = 2)),
            onMessageDismiss = {},
            editCallbacks = BedEditCallbacks.None,
            plantingCallbacks = PlantingMapCallbacks.None,
            overlayCallbacks = YardOverlayCallbacks.None,
            sheetCallbacks = PlantingCallbacks.None,
        )
    }
}

@Preview
@Composable
private fun EmptyYardScreenPreview() {
    GardenTheme {
        YardScreen(
            state = YardUiState(isLoaded = true, today = YardPreviewData.today),
            onMessageDismiss = {},
            editCallbacks = BedEditCallbacks.None,
            plantingCallbacks = PlantingMapCallbacks.None,
            overlayCallbacks = YardOverlayCallbacks.None,
            sheetCallbacks = PlantingCallbacks.None,
        )
    }
}
