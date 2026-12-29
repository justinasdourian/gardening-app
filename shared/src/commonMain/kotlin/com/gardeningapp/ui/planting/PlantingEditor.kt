package com.gardeningapp.ui.planting

import com.gardeningapp.data.AreaOverlapException
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.CropNames
import com.gardeningapp.data.CropSuggestion
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.Harvest
import com.gardeningapp.data.Planting
import com.gardeningapp.data.ReminderRepository
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.SeedPacket
import com.gardeningapp.data.SeedRepository
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.earliestClearDate
import com.gardeningapp.data.limitNotes
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.error_areas_overlap
import com.gardeningapp.shared.resources.error_cancel_plan_failed
import com.gardeningapp.shared.resources.error_clear_failed
import com.gardeningapp.shared.resources.error_save_failed
import com.gardeningapp.shared.resources.message_crop_added
import com.gardeningapp.shared.resources.message_crop_cleared
import com.gardeningapp.shared.resources.reminder_message_plan_canceled
import com.gardeningapp.ui.components.Message
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

/**
 * The planting half of the map: opening plantings, the plant and edit form, and clearing. It moves
 * [overlay] between the planting sheets and dialogs,
 * posts snackbar text to [message], and reads the current plantings through [plantingAt].
 */
class PlantingEditor(
    private val repository: GardenRepository,
    private val seeds: SeedRepository,
    private val scope: CoroutineScope,
    private val overlay: MutableStateFlow<PlantingOverlay>,
    private val message: MutableStateFlow<Message?>,
    reminders: ReminderRepository,
    private val today: () -> LocalDate,
    private val plantingAt: (Long) -> Planting?,
    /** The harvests logged for a planting still in the ground, oldest first. */
    private val harvestsOf: (Long) -> List<Harvest>,
    /** A new planting was saved. */
    private val onPlanted: () -> Unit,
) {
    private val followUp = PlantingFollowUp(seeds, reminders, today)
    private var suggestionJob: Job? = null

    /** Every crop, read once for each form. */
    private var allCrops: List<CropSuggestion>? = null
    private var newPacketCount = 0

    /** Opens the form to plant [area] of [bed]. */
    fun startPlanting(bed: Bed, area: BedArea) {
        allCrops = null
        overlay.value = PlantingOverlay.Form(
            PlantingForm(
                bedId = bed.id,
                bedName = bed.name,
                area = area,
                editingPlantingId = null,
                plantedDate = today(),
                drawnArea = BedAreas.toView(area, bed),
            ),
        )
        loadSuggestions()
    }

    /** Closes whatever sheet is open. "How much is left?" gives way to what was waiting behind it. */
    fun dismiss() {
        overlay.value = (overlay.value as? PlantingOverlay.AmountLeft)?.next ?: PlantingOverlay.None
    }

    /** A planned planting was just marked planted. */
    fun followUpPlanted(plantingId: Long) {
        scope.launch {
            val planting = repository.getPlanting(plantingId) ?: return@launch
            val isShowingDetails = overlay.value is PlantingOverlay.Details
            overlay.value = followUp.after(planting, isShowingDetails)
        }
    }

    /** Asks to cancel the plan of [plantingId], wherever she asked from. */
    fun startCancelingPlan(plantingId: Long, returnsToDetails: Boolean = true) {
        showDetails(plantingId)
        startClearing()
        overlay.update {
            if (it is PlantingOverlay.Clear) it.copy(returnsToDetails = returnsToDetails) else it
        }
    }

    /** Opens the details of [plantingId]. */
    fun showDetails(plantingId: Long) {
        overlay.value = PlantingOverlay.Details(plantingId)
    }

    fun startEditing() {
        val planting = detailsPlanting() ?: return
        allCrops = null
        overlay.value = PlantingOverlay.Form(
            PlantingForm(
                bedId = planting.bedId,
                bedName = "",
                area = planting.area,
                editingPlantingId = planting.id,
                plantedDate = planting.plantedDate,
                cropName = planting.cropName,
                variety = planting.variety.orEmpty(),
                plantCount = planting.plantCount ?: 1,
                notes = planting.notes.orEmpty(),
                sowing = planting.sowing,
                isSowingTouched = true,
                seedPacketId = planting.seedPacketId,
                latestDate = planting.firstHarvestDate,
            ),
        )
        loadSuggestions()
    }

    /** Editing returns to the details sheet. Planting closes, since there is nothing to show. */
    fun cancelForm() {
        val form = currentForm() ?: return
        overlay.value = form.editingPlantingId?.let(PlantingOverlay::Details) ?: PlantingOverlay.None
    }

    fun updateCropName(cropName: String) {
        updateForm { it.copy(cropName = cropName, errorRes = null).withPickChecked() }
        loadSuggestions()
    }

    fun updateVariety(variety: String) {
        updateForm { it.copy(variety = variety).withPickChecked() }
        loadSuggestions()
    }

    /** Picks a packet from "From your seeds", or unpicks it when it's already the pick. */
    fun pickPacket(packetId: Long) {
        updateForm { it.withPacketPicked(packetId) }
        loadSuggestions()
    }

    /** Sets how it went in, and keeps the crop's remembered way from replacing it. */
    fun updateSowing(sowing: Sowing) = updateForm { it.withSowing(sowing) }

    /** Opens Add a packet over the form, which waits as it is. */
    fun startNewPacket() {
        val form = currentForm() ?: return
        overlay.value = PlantingOverlay.NewPacket(form, ++newPacketCount)
    }

    /** Back to the form unchanged, from Add a packet closed without saving. */
    fun closeNewPacket() {
        val form = (overlay.value as? PlantingOverlay.NewPacket)?.form ?: return
        overlay.value = PlantingOverlay.Form(form)
    }

    /** Back to the form with the packet just added picked, and its crop and variety filled in. */
    fun addNewPacket(packetId: Long) {
        val form = (overlay.value as? PlantingOverlay.NewPacket)?.form ?: return
        scope.launch {
            val packet = seeds.observePacket(packetId).first()
            val packets = packet?.let { seeds.packetsFor(it.cropName) }.orEmpty()
            allCrops = null
            overlay.value = PlantingOverlay.Form(
                if (packet == null) {
                    form
                } else {
                    form.copy(
                        cropName = packet.cropName,
                        variety = packet.variety.orEmpty(),
                        packets = packets,
                        seedPacketId = packetId,
                        errorRes = null,
                    )
                },
            )
            loadSuggestions()
        }
    }

    fun updatePlantCount(plantCount: Int) = updateForm { it.copy(plantCount = plantCount.coerceAtLeast(1)) }

    fun updatePlantedDate(date: LocalDate) = updateForm { it.copy(plantedDate = date, errorRes = null) }

    fun updateFormNotes(notes: String) = updateForm { it.copy(notes = limitNotes(notes)) }

    fun save() {
        val form = currentForm()?.takeIf { it.canSave } ?: return
        updateForm { it.copy(isSaving = true, errorRes = null) }
        scope.launch {
            try {
                val savedId = savePlanting(form)
                val editing = form.editingPlantingId
                if (editing == null) {
                    message.value = Message(Res.string.message_crop_added, listOf(CropNames.clean(form.cropName)))
                    onPlanted()
                }
                overlay.value = editing?.let { PlantingOverlay.Details(it) } ?: afterNew(savedId)
            } catch (e: AreaOverlapException) {
                failSave(Res.string.error_areas_overlap)
            } catch (e: IllegalArgumentException) {
                failSave(Res.string.error_save_failed)
            }
        }
    }

    fun startClearing() {
        val planting = detailsPlanting() ?: return
        val today = today()
        val removalDate = defaultRemovalDate(planting, today)
        // Removal can't be future-dated, except a planned planting, which can only come out on its planned date.
        val lastHarvest = harvestsOf(planting.id).lastOrNull()?.date
        overlay.value = PlantingOverlay.Clear(
            planting.id,
            removalDate,
            latestDate = removalDate,
            notes = planting.notes.orEmpty(),
            isCancelingPlan = planting.isPlanned,
            earliestDate = earliestClearDate(planting.plantedDate, lastHarvest, planting.ownHarvestStartDate),
            hasHarvests = lastHarvest != null,
        )
    }

    /** Opens the full-screen notes editor for the open planting. */
    fun startEditingNotes() {
        val planting = detailsPlanting() ?: return
        overlay.value = PlantingOverlay.Notes(planting.id)
    }

    fun updateClearNotes(notes: String) {
        overlay.update { if (it is PlantingOverlay.Clear) it.copy(notes = limitNotes(notes)) else it }
    }

    /** Keeps what was typed in the clear sheet even when the square isn't cleared. */
    fun saveClearNotes() {
        val clear = overlay.value as? PlantingOverlay.Clear ?: return
        // Canceling a plan has no notes field.
        if (clear.isCancelingPlan) return
        val planting = plantingAt(clear.plantingId) ?: return
        if (clear.notes.trimEnd() == planting.notes.orEmpty().trimEnd()) return
        // The screen may be closing for good, which would otherwise cancel the write.
        scope.launch { withContext(NonCancellable) { repository.updateNotes(planting.id, clear.notes) } }
    }

    fun cancelClearing() {
        val clear = overlay.value as? PlantingOverlay.Clear ?: return
        saveClearNotes()
        overlay.value = if (clear.returnsToDetails) {
            PlantingOverlay.Details(clear.plantingId)
        } else {
            PlantingOverlay.None
        }
    }

    fun updateRemovedDate(date: LocalDate) {
        overlay.update {
            if (it is PlantingOverlay.Clear) it.copy(removedDate = minOf(date, it.latestDate), errorRes = null) else it
        }
    }

    fun confirmClear() {
        val clear = overlay.value as? PlantingOverlay.Clear ?: return
        val planting = plantingAt(clear.plantingId) ?: run {
            overlay.value = PlantingOverlay.None
            return
        }
        scope.launch {
            try {
                if (clear.isCancelingPlan) {
                    val undo = repository.cancelPlan(planting.id)
                    val name = listOf(planting.displayName)
                    message.value = Message(Res.string.reminder_message_plan_canceled, name, undo)
                } else {
                    val undo = repository.clearSquare(planting.id, clear.removedDate, clear.notes)
                    message.value = Message(Res.string.message_crop_cleared, listOf(planting.cropName), undo)
                }
                overlay.value = PlantingOverlay.None
            } catch (e: IllegalArgumentException) {
                overlay.value = clear.copy(errorRes = clear.failureRes)
            } catch (e: IllegalStateException) {
                // The plan was planted or canceled while the dialog was open, so it can't be canceled any more.
                overlay.value = clear.copy(errorRes = clear.failureRes)
            }
        }
    }

    private val PlantingOverlay.Clear.failureRes: StringResource
        get() = if (isCancelingPlan) Res.string.error_cancel_plan_failed else Res.string.error_clear_failed

    private suspend fun afterNew(plantingId: Long): PlantingOverlay = repository.getPlanting(plantingId)
        ?.let { followUp.after(it, isShowingDetails = false) }
        ?: PlantingOverlay.None

    /** Returns the planting's id. */
    private suspend fun savePlanting(form: PlantingForm): Long {
        val sowing = requireNotNull(form.sowing) { "Save is off until sowing is picked" }
        val plantCount = form.plantCount.takeIf { sowing == Sowing.Planted }
        return if (form.editingPlantingId == null) {
            repository.plant(
                bedId = form.bedId,
                area = form.area,
                cropName = form.cropName,
                variety = form.variety,
                sowing = sowing,
                plantCount = plantCount,
                plantedDate = form.plantedDate,
                notes = form.notes,
                seedPacketId = form.seedPacketId,
                today = today(),
            )
        } else {
            repository.updatePlanting(
                plantingId = form.editingPlantingId,
                cropName = form.cropName,
                variety = form.variety,
                sowing = sowing,
                plantCount = plantCount,
                plantedDate = form.plantedDate,
                notes = form.notes,
                seedPacketId = form.seedPacketId,
                today = today(),
            )
            form.editingPlantingId
        }
    }

    fun updateAmountLeft(amount: SeedAmount) {
        overlay.update { if (it is PlantingOverlay.AmountLeft) it.copy(selected = amount) else it }
    }

    fun saveAmountLeft() {
        val left = overlay.value as? PlantingOverlay.AmountLeft ?: return
        overlay.value = left.next
        if (left.selected != left.packet.amount) {
            scope.launch {
                try {
                    seeds.setAmount(left.packet.id, left.selected)
                } catch (e: IllegalArgumentException) {
                    // The packet was deleted from the Seeds tab meanwhile, so there is nothing to update.
                }
            }
        }
    }

    private fun failSave(errorRes: StringResource) = updateForm { it.copy(isSaving = false, errorRes = errorRes) }

    /** Replaces in-flight lookups, so suggestions always match the latest text. */
    private fun loadSuggestions() {
        val form = currentForm() ?: return
        suggestionJob?.cancel()
        suggestionJob = scope.launch {
            val cropName = form.cropName.trim()
            val variety = form.variety.trim()
            val all = allCrops ?: repository.crops.allCrops().also { allCrops = it }
            val crops = all.filter {
                CropNames.matchesWordStart(it.name, cropName) && !it.name.equals(cropName, ignoreCase = true)
            }
            val packets = packetsFor(form, cropName)
            val varieties = if (cropName.isEmpty()) {
                emptyList()
            } else {
                repository.crops.suggestVarieties(cropName, variety).filterNot { it.equals(variety, ignoreCase = true) }
            }
            val remembered = cropName.takeIf { it.isNotEmpty() }?.let { repository.crops.rememberedSowing(it) }
            updateForm {
                it.copy(
                    cropSuggestions = crops,
                    varietySuggestions = varieties.take(MAX_SUGGESTIONS),
                    packets = packets,
                    sowing = if (it.isSowingTouched) it.sowing else remembered,
                )
            }
        }
    }

    /** The crop's usable packets, plus the one [form] is linked to even if it's used up, newest year first. */
    private suspend fun packetsFor(form: PlantingForm, cropName: String): List<SeedPacket> {
        val usable = seeds.packetsFor(cropName)
        val linked = form.seedPacketId?.takeIf { id -> usable.none { it.id == id } }
            ?.let { seeds.observePacket(it).first() }
            ?.takeIf { CropNames.key(it.cropName) == CropNames.key(cropName) }
        return usable + listOfNotNull(linked)
    }

    private fun detailsPlanting(): Planting? = (overlay.value as? PlantingOverlay.Details)?.let {
        plantingAt(it.plantingId)
    }

    private fun currentForm(): PlantingForm? = (overlay.value as? PlantingOverlay.Form)?.form

    private fun updateForm(change: (PlantingForm) -> PlantingForm) {
        overlay.update { if (it is PlantingOverlay.Form) PlantingOverlay.Form(change(it.form)) else it }
    }

    private companion object {
        /** Variety chips shown under the field. More would push the form off screen. */
        const val MAX_SUGGESTIONS = 5
    }
}
