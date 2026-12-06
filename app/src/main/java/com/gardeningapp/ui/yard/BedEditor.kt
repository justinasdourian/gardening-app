package com.gardeningapp.ui.yard

import com.gardeningapp.R
import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedLimitException
import com.gardeningapp.data.BedNameTakenException
import com.gardeningapp.data.BedOverlapException
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardGeometry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The bed half of [YardViewModel]: adding beds, selecting one to edit, dragging, rotating and renaming. It
 * moves [mode] and [overlay], posts notes to [message], and reads the current beds through [beds].
 */
class BedEditor(
    private val repository: GardenRepository,
    private val scope: CoroutineScope,
    private val mode: MutableStateFlow<YardMode>,
    private val overlay: MutableStateFlow<Overlay>,
    private val message: MutableStateFlow<YardMessage?>,
    private val beds: () -> List<Bed>,
) {
    fun startAdding() {
        if (beds().size >= GardenRepository.MAX_BEDS) {
            overlay.value = Overlay.YardFull
            return
        }
        scope.launch {
            overlay.value = Overlay.AddBed(AddBedForm(name = repository.nextDefaultBedName()))
        }
    }

    fun updateNewBedName(name: String) = updateAddForm {
        it.copy(name = name.take(AddBedForm.MAX_NAME_LENGTH), errorRes = null)
    }

    fun updateNewBedSize(width: Int, length: Int) = updateAddForm { it.withSize(width, length).copy(errorRes = null) }

    /** Adds the bed at the free spot nearest [near], the yard cell at the middle of the map, and opens it for editing. */
    fun addBed(near: YardCell) {
        val form = (overlay.value as? Overlay.AddBed)?.form?.takeIf { it.canAdd } ?: return
        updateAddForm { it.copy(isSaving = true, errorRes = null) }
        scope.launch {
            try {
                val placement = repository.findOpenPlacement(rowCount = form.length, columnCount = form.width, near)
                val id = repository.addBed(form.name, rowCount = form.length, columnCount = form.width, placement)
                overlay.value = Overlay.None
                mode.value = YardMode.Editing(id)
                message.value = YardMessage(R.string.message_bed_added, form.name.trim())
            } catch (e: BedLimitException) {
                // Another change filled the yard while the sheet was open.
                overlay.value = Overlay.YardFull
            } catch (e: BedNameTakenException) {
                failAdd(R.string.error_bed_name_taken)
            } catch (e: BedOverlapException) {
                failAdd(R.string.error_add_bed_failed)
            } catch (e: IllegalArgumentException) {
                failAdd(R.string.error_add_bed_failed)
            }
        }
    }

    /** Selects a bed, opening its tray. Selecting the bed already selected changes nothing. */
    fun edit(bedId: Long) {
        if (beds().none { it.id == bedId }) return
        if ((mode.value as? YardMode.Editing)?.bedId != bedId) mode.value = YardMode.Editing(bedId)
    }

    fun finishEditing() {
        mode.value = YardMode.Garden
    }

    /** A finger is moving the selected bed so its corner would be at [placement]. */
    fun drag(bedId: Long, placement: BedPlacement) {
        val bed = beds().firstOrNull { it.id == bedId } ?: return
        val footprint = YardGeometry.footprint(bed.rowCount, bed.columnCount, placement)
        val isValid = beds().none { it.id != bedId && it.footprint.overlaps(footprint) }
        mode.value = YardMode.Editing(bedId, BedDrag(placement, isValid))
    }

    /** The finger lifted. A valid spot is saved; an invalid one is dropped, so the bed slides back. */
    fun drop() {
        val editing = mode.value as? YardMode.Editing ?: return
        val drag = editing.drag ?: return
        scope.launch {
            try {
                if (drag.isValid) {
                    repository.placeBed(editing.bedId, drag.placement)
                } else {
                    message.value = YardMessage(R.string.message_bed_overlap)
                }
            } catch (e: BedOverlapException) {
                message.value = YardMessage(R.string.message_bed_overlap)
            } finally {
                // Cleared only after the save, so the bed doesn't flick back to its old spot first.
                mode.update { if (it is YardMode.Editing) it.copy(drag = null) else it }
            }
        }
    }

    fun rotate() {
        val bed = beds().firstOrNull { it.id == (mode.value as? YardMode.Editing)?.bedId } ?: return
        val turned = YardGeometry.rotateClockwise(bed.rowCount, bed.columnCount, bed.placement)
        val footprint = YardGeometry.footprint(bed.rowCount, bed.columnCount, turned)
        if (beds().any { it.id != bed.id && it.footprint.overlaps(footprint) }) {
            message.value = YardMessage(R.string.message_no_room_to_rotate)
            return
        }
        scope.launch { repository.placeBed(bed.id, turned) }
    }

    fun startRenaming() {
        val bed = beds().firstOrNull { it.id == (mode.value as? YardMode.Editing)?.bedId } ?: return
        overlay.value = Overlay.RenameBed(bed.id, bed.name)
    }

    fun updateRename(name: String) {
        overlay.update {
            if (it is Overlay.RenameBed) it.copy(name = name.take(AddBedForm.MAX_NAME_LENGTH), errorRes = null) else it
        }
    }

    fun confirmRename() {
        val rename = overlay.value as? Overlay.RenameBed ?: return
        if (rename.name.isBlank()) return
        scope.launch {
            try {
                repository.renameBed(rename.bedId, rename.name)
                overlay.value = Overlay.None
            } catch (e: BedNameTakenException) {
                overlay.update {
                    if (it is Overlay.RenameBed) it.copy(errorRes = R.string.error_bed_name_taken) else it
                }
            } catch (e: IllegalStateException) {
                // The bed was archived or removed while the dialog was open, so there is nothing to rename.
                overlay.value = Overlay.None
            }
        }
    }

    fun dismissMessage() {
        message.value = null
    }

    private fun failAdd(errorRes: Int) = updateAddForm { it.copy(isSaving = false, errorRes = errorRes) }

    private fun updateAddForm(change: (AddBedForm) -> AddBedForm) {
        overlay.update { if (it is Overlay.AddBed) Overlay.AddBed(change(it.form)) else it }
    }
}
