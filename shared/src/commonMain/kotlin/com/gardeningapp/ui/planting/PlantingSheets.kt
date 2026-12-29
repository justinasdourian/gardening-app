package com.gardeningapp.ui.planting

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import com.gardeningapp.data.Bed
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.Planting
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.ui.harvests.HarvestCallbacks
import com.gardeningapp.ui.notes.NotesEditorRoute
import com.gardeningapp.ui.reminders.ReminderBook
import com.gardeningapp.ui.reminders.ReminderCallbacks
import com.gardeningapp.ui.reminders.plantingRows
import com.gardeningapp.ui.reminders.remindersLostByCanceling
import com.gardeningapp.ui.seeds.PacketFormRoute
import com.gardeningapp.ui.timing.TimingCallbacks
import com.gardeningapp.ui.timing.TimingSection
import com.gardeningapp.ui.timing.TimingState
import com.gardeningapp.ui.timing.fertilizeOffer
import kotlinx.datetime.LocalDate

/** Keeps the packet form's view models apart from the Seeds tab's, which count up from zero. */
private const val NEW_PACKET_KEY_BASE = 1_000_000

/** The planting sheets and dialogs for [overlay]: details, the form, notes and clearing. */
@Composable
fun PlantingSheets(
    overlay: PlantingOverlay,
    plantingById: (Long) -> Planting?,
    bedById: (Long) -> Bed?,
    packets: Map<Long, SeedPacket>,
    book: ReminderBook,
    today: LocalDate,
    callbacks: PlantingCallbacks,
    reminderCallbacks: ReminderCallbacks,
    message: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    detailsModifier: Modifier = Modifier,
    onFormTopChange: (Float) -> Unit = {},
    /** Keeps each screen's Add a packet view models apart. */
    packetKeyBase: Int = NEW_PACKET_KEY_BASE,
    /** The logged harvests of plantings still in the ground, oldest first. */
    harvests: Map<Long, List<Harvest>> = emptyMap(),
    harvestCallbacks: HarvestCallbacks = HarvestCallbacks.None,
    /** The harvest animation over a planting's details. */
    detailsAnimation: @Composable BoxScope.() -> Unit = {},
    timing: TimingState = TimingState(),
    timingCallbacks: TimingCallbacks = TimingCallbacks.None,
) {
    when (overlay) {
        PlantingOverlay.None -> Unit

        is PlantingOverlay.Details -> plantingById(overlay.plantingId)?.let { planting ->
            PlantingDetailsSheet(
                planting = planting,
                bedName = bedById(planting.bedId)?.name.orEmpty(),
                packet = planting.seedPacketId?.let { packets[it] },
                reminders = plantingRows(planting, book, today),
                lastTimes = overlay.lastTimes,
                today = today,
                onEditClick = callbacks.onEditClick,
                onClearClick = callbacks.onClearClick,
                onNotesClick = callbacks.onNotesClick,
                onDismiss = callbacks.onDismiss,
                reminderCallbacks = reminderCallbacks,
                message = message,
                modifier = modifier,
                harvests = harvests[planting.id].orEmpty(),
                harvestCallbacks = harvestCallbacks,
                animation = detailsAnimation,
                contentModifier = detailsModifier,
                suggestion = {
                    DisposableEffect(planting.id) {
                        onDispose { timingCallbacks.onDetailsClose(planting.id) }
                    }
                    TimingSection(
                        planting = planting,
                        offer = fertilizeOffer(planting, book, today),
                        timing = timing,
                        today = today,
                        callbacks = timingCallbacks,
                    )
                },
            )
        }

        is PlantingOverlay.Notes -> plantingById(overlay.plantingId)?.let { planting ->
            NotesEditorRoute(plantingId = planting.id, onClose = callbacks.onDismiss)
        }

        is PlantingOverlay.Form -> PlantingFormSheet(
            form = overlay.form,
            today = today,
            onCropNameChange = callbacks.onCropNameChange,
            onVarietyChange = callbacks.onVarietyChange,
            onSowingChange = callbacks.onSowingChange,
            onPlantCountChange = callbacks.onPlantCountChange,
            onPlantedDateChange = callbacks.onPlantedDateChange,
            onNotesChange = callbacks.onNotesChange,
            onPacketPick = callbacks.onPacketPick,
            onNewPacketClick = callbacks.onNewPacketClick,
            onCancel = callbacks.onFormCancel,
            onSave = callbacks.onSave,
            onDismiss = callbacks.onDismiss,
            onTopChange = onFormTopChange,
        )

        is PlantingOverlay.NewPacket -> PacketFormRoute(
            initialCrop = overlay.form.cropName,
            formKey = packetKeyBase + overlay.openCount,
            onClose = callbacks.onNewPacketClose,
            onSave = { saved -> saved.id?.let(callbacks.onNewPacketSaved) ?: callbacks.onNewPacketClose() },
            onSaveAndAddAnother = {},
            toast = null,
            canAddAnother = false,
        )

        is PlantingOverlay.Clear -> plantingById(overlay.plantingId)?.let { planting ->
            if (overlay.isCancelingPlan) {
                CancelPlanDialog(
                    name = planting.displayName,
                    bedName = bedById(planting.bedId)?.name.orEmpty(),
                    reminderCount = remindersLostByCanceling(planting, book, today),
                    errorRes = overlay.errorRes,
                    onConfirm = callbacks.onClearConfirm,
                    onCancel = callbacks.onClearCancel,
                )
            } else {
                LifecycleStartEffect(overlay.plantingId) {
                    onStopOrDispose { callbacks.onClearNotesLeave() }
                }
                ClearSquareSheet(
                    planting = planting,
                    removedDate = overlay.removedDate,
                    latestDate = overlay.latestDate,
                    notes = overlay.notes,
                    today = today,
                    errorRes = overlay.errorRes,
                    onRemovedDateChange = callbacks.onRemovedDateChange,
                    onNotesChange = callbacks.onClearNotesChange,
                    onNotesLeave = callbacks.onClearNotesLeave,
                    onConfirm = callbacks.onClearConfirm,
                    onCancel = callbacks.onClearCancel,
                    earliestDate = overlay.earliestDate,
                    hasHarvests = overlay.hasHarvests,
                )
            }
        }

        is PlantingOverlay.AmountLeft -> AmountLeftSheet(
            packet = overlay.packet,
            selected = overlay.selected,
            onSelect = callbacks.onAmountLeftChange,
            onSave = callbacks.onAmountLeftSave,
            onSkip = callbacks.onDismiss,
        )
    }
}
