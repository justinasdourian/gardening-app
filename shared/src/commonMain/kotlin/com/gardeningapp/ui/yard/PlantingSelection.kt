package com.gardeningapp.ui.yard

import com.gardeningapp.data.Bed
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.BedAreas
import com.gardeningapp.data.BedPoint
import com.gardeningapp.data.Planting
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.message_areas_overlap
import com.gardeningapp.ui.components.Message
import com.gardeningapp.ui.planting.PlantingEditor
import com.gardeningapp.ui.planting.PlantingOverlay
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * What is selected on the map, and the new planting being placed: taps on a bed's ground, the two trays and their
 * actions. It moves [mode] and hands the sheets to [editor].
 */
class PlantingSelection(
    private val mode: MutableStateFlow<YardMode>,
    private val overlay: MutableStateFlow<PlantingOverlay>,
    private val editor: PlantingEditor,
    private val mover: PlantingMover,
    private val message: MutableStateFlow<Message?>,
    private val state: () -> YardUiState,
) {
    /**
     * A tap at [point] on [bedId]'s ground. It selects the planting under it (or the nearest within [target] units),
     * else starts a new one-foot planting there if one fits, else does nothing. [reach] is the magnet's reach in units.
     * While plantings are being shown so a bed can be removed, taps only select.
     */
    fun tapGround(bedId: Long, point: BedPoint, reach: Int, target: Int) {
        if (overlay.value != PlantingOverlay.None) return
        val current = mode.value
        val bed = bed(bedId) ?: return
        val plantings = plantingsIn(bedId)
        val areas = plantings.map { it.area }
        if (current is YardMode.NewPlanting && current.bedId == bedId && BedAreas.holds(current.area, point)) return
        val hit = BedAreas.hit(point, areas, target)
        if (hit != null) {
            select(plantings[hit].id)
            return
        }
        if (highlightedBedId(current) != null) return
        val spot = BedAreas.spotAt(point, areaOf(bed), areas, reach) ?: return
        mode.value = YardMode.NewPlanting(bedId, spot)
    }

    fun select(plantingId: Long) {
        if (state().plantingById(plantingId) == null) return
        mode.value = YardMode.PlantingSelected(plantingId, highlightedBedId(mode.value))
    }

    /** Drops the selection or the new planting. */
    fun deselect() {
        when (val current = mode.value) {
            is YardMode.PlantingSelected ->
                mode.value = current.highlightedBedId?.let(YardMode::Highlight) ?: YardMode.Garden

            is YardMode.NewPlanting -> mode.value = YardMode.Garden

            else -> Unit
        }
    }

    /** Starts a new planting on the first open whole foot, for screen readers. Does nothing when there is none. */
    fun addFirstOpen(bedId: Long) {
        val bed = bed(bedId) ?: return
        val spot = BedAreas.firstOpenSpot(areaOf(bed), plantingsIn(bedId).map { it.area }) ?: return
        mode.value = YardMode.NewPlanting(bedId, spot)
    }

    fun resizeNew(area: BedArea) {
        val current = mode.value as? YardMode.NewPlanting ?: return
        mode.value = current.copy(area = area)
    }

    fun moveNew(bedId: Long, area: BedArea) {
        if (mode.value is YardMode.NewPlanting) mode.value = YardMode.NewPlanting(bedId, area)
    }

    /** Moves the selected planting to the first open place in [bedId], for screen readers. */
    fun moveToBed(bedId: Long) {
        val selected = state().selected ?: return
        val from = bed(selected.bedId) ?: return
        val to = bed(bedId) ?: return
        val spot = roomFor(selected.area, from, to, plantingsIn(bedId).map { it.area }) ?: return
        mover.move(selected.id, bedId, spot)
    }

    /** A planting was dropped on another one, so it went back. */
    fun refuseDrop() {
        message.value = Message(Res.string.message_areas_overlap)
    }

    /** Opens the form for the new planting. */
    fun next() {
        val current = mode.value as? YardMode.NewPlanting ?: return
        val bed = bed(current.bedId) ?: return
        editor.startPlanting(bed, current.area)
    }

    /** The new planting was saved, so its outline goes. */
    fun onPlanted() {
        if (mode.value is YardMode.NewPlanting) mode.value = YardMode.Garden
    }

    /** Drops the selection once its planting is no longer in [plantings], such as after clearing it. */
    fun forgetMissing(plantings: List<Planting>) {
        val selected = mode.value as? YardMode.PlantingSelected ?: return
        if (plantings.none { it.id == selected.plantingId }) deselect()
    }

    /** Does [nudge] to the selected planting, one inch at a time, for screen readers. */
    fun nudge(nudge: PlantingNudge) {
        val selected = state().selected ?: return
        val bed = bed(selected.bedId) ?: return
        val others = plantingsIn(bed.id).filter { it.id != selected.id }.map { it.area }
        val area = nudge.applyTo(selected.area, bed, others)
        if (area == selected.area) return
        if (nudge.isMove) mover.move(selected.id, bed.id, area) else mover.resize(selected.id, area)
    }

    fun showDetails() {
        selectedId()?.let(editor::showDetails)
    }

    /** Opens the clear dialog, or the cancel-plan one for a planned planting, for the selected planting. */
    fun startClearing() {
        showDetails()
        editor.startClearing()
    }

    private fun selectedId() = (mode.value as? YardMode.PlantingSelected)?.plantingId

    private fun highlightedBedId(current: YardMode) = when (current) {
        is YardMode.Highlight -> current.bedId
        is YardMode.PlantingSelected -> current.highlightedBedId
        else -> null
    }

    private fun bed(bedId: Long): Bed? = state().beds.firstOrNull { it.id == bedId }

    private fun plantingsIn(bedId: Long) = state().plantings[bedId].orEmpty()

    private fun areaOf(bed: Bed) = BedArea.bed(bed.rowCount, bed.columnCount)
}
