package com.gardeningapp.ui.harvests

import com.gardeningapp.data.Harvest
import com.gardeningapp.data.HarvestRepository
import com.gardeningapp.data.Planting
import com.gardeningapp.data.limitNotes
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.message_crop_cleared
import com.gardeningapp.shared.resources.message_harvest_deleted
import com.gardeningapp.shared.resources.message_harvest_logged
import com.gardeningapp.shared.resources.message_harvest_updated
import com.gardeningapp.shared.resources.reminder_message_save_failed
import com.gardeningapp.ui.components.Message
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * Logging, editing and deleting harvests. It moves [sheet] and posts what happened, with Undo, to [message].
 * [harvestsOf] are the harvests of a planting that is on screen.
 */
class HarvestEditor(
    private val repository: HarvestRepository,
    private val scope: CoroutineScope,
    private val sheet: MutableStateFlow<HarvestSheet>,
    private val message: MutableStateFlow<Message?>,
    private val today: () -> LocalDate,
    private val plantingAt: (Long) -> Planting?,
    private val harvestsOf: (Long) -> List<Harvest>,
    /** A harvest was logged and the planting cleared with it. */
    private val onCleared: (plantingId: Long) -> Unit = {},
    /** A new harvest was saved, of the planting as it was before. */
    private val onLogged: (Planting) -> Unit = {},
) {
    fun log(plantingId: Long) {
        if (plantingAt(plantingId) == null) return
        sheet.value = HarvestSheet.Open(HarvestForm(plantingId, harvestId = null, date = today()))
    }

    fun edit(harvest: Harvest) {
        sheet.value = HarvestSheet.Open(
            HarvestForm(harvest.plantingId, harvest.id, harvest.date, harvest.details.orEmpty()),
        )
    }

    fun dismiss() {
        sheet.value = HarvestSheet.None
    }

    /** Closes the sheet once its planting is no longer among [plantingIds], so it can't come back later. */
    fun forgetMissing(plantingIds: Set<Long>) {
        val open = sheet.value as? HarvestSheet.Open ?: return
        if (open.form.plantingId !in plantingIds) dismiss()
    }

    fun changeDate(date: LocalDate) = updateForm { it.copy(date = date) }

    fun changeDetails(details: String) = updateForm { it.copy(details = limitNotes(details)) }

    fun setClearing(isClearing: Boolean) = updateForm { it.copy(isClearing = isClearing) }

    fun askDelete() = updateSheet { it.copy(isConfirmingDelete = true) }

    fun keep() = updateSheet { it.copy(isConfirmingDelete = false) }

    fun delete() {
        val id = (sheet.value as? HarvestSheet.Open)?.form?.harvestId ?: return
        dismiss()
        attempt {
            val undo = repository.delete(id)
            message.value = Message(Res.string.message_harvest_deleted, undo = undo)
        }
    }

    fun save() {
        val form = (sheet.value as? HarvestSheet.Open)?.form?.takeUnless { it.isSaving } ?: return
        val planting = plantingAt(form.plantingId) ?: run {
            message.value = Message(Res.string.reminder_message_save_failed)
            return
        }
        val isClearing = form.willClear(planting, harvestsOf(planting.id))
        updateForm { it.copy(isSaving = true) }
        attempt(onFailure = { updateForm { it.copy(isSaving = false) } }) {
            val saved = when {
                form.harvestId != null -> Message(
                    Res.string.message_harvest_updated,
                    undo = repository.edit(form.harvestId, form.date, form.details, today()),
                )

                isClearing -> Message(
                    Res.string.message_crop_cleared,
                    listOf(planting.cropName),
                    repository.logAndClear(planting.id, form.date, form.details, today()),
                )

                else -> Message(
                    Res.string.message_harvest_logged,
                    undo = repository.log(planting.id, form.date, form.details, today()),
                )
            }
            dismiss()
            if (isClearing) onCleared(planting.id)
            message.value = saved
            if (form.harvestId == null) onLogged(planting)
        }
    }

    private fun updateSheet(change: (HarvestSheet.Open) -> HarvestSheet.Open) {
        sheet.update { if (it is HarvestSheet.Open) change(it) else it }
    }

    private fun updateForm(change: (HarvestForm) -> HarvestForm) = updateSheet { it.copy(form = change(it.form)) }

    /** Runs a write, and says so when it can't be saved, such as when the planting was cleared meanwhile. */
    private fun attempt(onFailure: () -> Unit = {}, block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (e: IllegalArgumentException) {
                fail(onFailure)
            } catch (e: IllegalStateException) {
                fail(onFailure)
            }
        }
    }

    private fun fail(onFailure: () -> Unit) {
        onFailure()
        message.value = Message(Res.string.reminder_message_save_failed)
    }
}
