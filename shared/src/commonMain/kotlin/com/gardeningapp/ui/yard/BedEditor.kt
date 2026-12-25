package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedLimitException
import com.gardeningapp.data.BedNameTakenException
import com.gardeningapp.data.BedOverlapException
import com.gardeningapp.data.BedPlacement
import com.gardeningapp.data.GardenRepository
import com.gardeningapp.data.YardCell
import com.gardeningapp.data.YardGeometry
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.error_add_bed_failed
import com.gardeningapp.shared.resources.error_bed_name_taken
import com.gardeningapp.shared.resources.message_bed_added
import com.gardeningapp.shared.resources.message_bed_overlap
import com.gardeningapp.shared.resources.message_no_room_to_rotate
import com.gardeningapp.ui.components.Message
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The bed half of [YardViewModel]: placing and adding beds, selecting one to edit, dragging, rotating and renaming. It
 * moves [mode] and [overlay], posts notes to [message], and reads the current beds through [beds].
 */
class BedEditor(
    private val repository: GardenRepository,
    private val scope: CoroutineScope,
    private val mode: MutableStateFlow<YardMode>,
    private val overlay: MutableStateFlow<Overlay>,
    private val message: MutableStateFlow<Message?>,
    private val beds: () -> List<Bed>,
) {
    /**
     * Opens the add-a-bed outline centered on [at], or moves the one already open there. At the bed limit it says so
     * instead. A bed being edited or emptied comes first, so this does nothing then. A selection or a new planting is
     * dropped for it.
     */
    fun startAdding(at: YardCell) {
        val current = mode.value
        if (current is YardMode.Editing || current.isEmptyingBed) return
        if (beds().size >= GardenRepository.MAX_BEDS) {
            overlay.value = Overlay.YardFull
            return
        }
        val adding = current as? YardMode.Adding
        val rows = adding?.rowCount ?: YardMode.Adding.DEFAULT_ROWS
        val columns = adding?.columnCount ?: YardMode.Adding.DEFAULT_COLUMNS
        mode.value = YardMode.Adding(
            YardMode.Adding.centeredOn(at, rows, columns),
            rows,
            columns,
            name = adding?.name.orEmpty(),
        )
        if (adding == null) loadDefaultName()
    }

    /** Opens the outline at the open spot nearest [near], for people who can't press and hold on the map. */
    fun startAddingInOpenGround(near: YardCell) {
        if (mode.value !is YardMode.Garden && mode.value !is YardMode.NewPlanting) return
        if (beds().size >= GardenRepository.MAX_BEDS) {
            overlay.value = Overlay.YardFull
            return
        }
        scope.launch {
            val placement = repository.findOpenPlacement(
                YardMode.Adding.DEFAULT_ROWS,
                YardMode.Adding.DEFAULT_COLUMNS,
                near,
            )
            if (mode.value is YardMode.Garden || mode.value is YardMode.NewPlanting) {
                mode.value = YardMode.Adding(placement, YardMode.Adding.DEFAULT_ROWS, YardMode.Adding.DEFAULT_COLUMNS)
                loadDefaultName()
            }
        }
    }

    /** A finger moved the outline so its top-left corner is at [placement]. */
    fun moveAdding(placement: BedPlacement) = updateAdding {
        it.copy(
            placement = BedPlacement(
                placement.yardX.coerceIn(-YardGeometry.MAX_COORDINATE, YardGeometry.MAX_COORDINATE),
                placement.yardY.coerceIn(-YardGeometry.MAX_COORDINATE, YardGeometry.MAX_COORDINATE),
            ),
        )
    }

    /** Resizes the outline from its top-left corner. */
    fun resizeAdding(width: Int, length: Int) = updateAdding {
        it.copy(
            columnCount = width.coerceIn(GardenRepository.BED_SIZE_RANGE),
            rowCount = length.coerceIn(GardenRepository.BED_SIZE_RANGE),
        )
    }

    fun cancelAdding() {
        if (mode.value is YardMode.Adding) mode.value = YardMode.Garden
    }

    /** Adds the bed where the outline is, and opens it for editing. Does nothing while the outline overlaps a bed. */
    fun confirmAdding() {
        val adding = mode.value as? YardMode.Adding ?: return
        if (adding.name.isBlank() || adding.isSaving || beds().any { it.footprint.overlaps(adding.footprint) }) return
        updateAdding { it.copy(isSaving = true) }
        scope.launch {
            try {
                val id = repository.addBed(adding.name, adding.rowCount, adding.columnCount, adding.placement)
                mode.value = YardMode.Editing(id)
                message.value = Message(Res.string.message_bed_added, listOf(adding.name))
            } catch (e: BedLimitException) {
                // Another change filled the yard while the panel was open.
                mode.value = YardMode.Garden
                overlay.value = Overlay.YardFull
            } catch (e: BedNameTakenException) {
                // The default name was taken meanwhile, so take the next one and let them add again.
                val name = repository.nextDefaultBedName()
                updateAdding { it.copy(name = name, isSaving = false) }
            } catch (e: BedOverlapException) {
                failAdd()
            } catch (e: IllegalArgumentException) {
                failAdd()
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
                    message.value = Message(Res.string.message_bed_overlap)
                }
            } catch (e: BedOverlapException) {
                message.value = Message(Res.string.message_bed_overlap)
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
            message.value = Message(Res.string.message_no_room_to_rotate)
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
            if (it is Overlay.RenameBed) it.copy(name = name.take(MAX_NAME_LENGTH), errorRes = null) else it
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
                    if (it is Overlay.RenameBed) it.copy(errorRes = Res.string.error_bed_name_taken) else it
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

    private val YardMode.isEmptyingBed: Boolean
        get() = this is YardMode.Highlight || (this is YardMode.PlantingSelected && highlightedBedId != null)

    private fun failAdd() {
        updateAdding { it.copy(isSaving = false) }
        message.value = Message(Res.string.error_add_bed_failed)
    }

    private fun loadDefaultName() {
        scope.launch {
            val name = repository.nextDefaultBedName()
            updateAdding { if (it.name.isEmpty()) it.copy(name = name) else it }
        }
    }

    private fun updateAdding(change: (YardMode.Adding) -> YardMode.Adding) {
        mode.update { if (it is YardMode.Adding) change(it) else it }
    }

    companion object {
        /** Longest bed name, so it still reads on a tag above a small bed. */
        const val MAX_NAME_LENGTH = 30
    }
}
