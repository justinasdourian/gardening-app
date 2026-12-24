package com.gardeningapp.data

import com.gardeningapp.data.entity.HarvestEntity
import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.ReminderEntity
import com.gardeningapp.data.entity.SavedReminderEntity
import com.gardeningapp.data.entity.UsualReminderEntity
import kotlinx.datetime.LocalDate

/**
 * What one action changed, to take it back with [UndoRepository.undo]: the reminder and harvest rows as they were, the
 * ones it added, the plantings whose dates or flags it changed, a usual timing (null meaning there was no row), and
 * entries of her list that it removed or added.
 */
class GardenUndo internal constructor(
    internal val reminders: List<ReminderEntity> = emptyList(),
    internal val addedReminderIds: List<Long> = emptyList(),
    internal val plantings: List<PlantingChange> = emptyList(),
    internal val usual: Map<ReminderType, UsualReminderEntity?> = emptyMap(),
    internal val saved: List<SavedReminderEntity> = emptyList(),
    internal val addedSavedIds: List<Long> = emptyList(),
    internal val harvests: List<HarvestEntity> = emptyList(),
    /** Harvests an edit changed. One deleted since stays deleted, unlike those in [harvests]. */
    internal val editedHarvests: List<HarvestEntity> = emptyList(),
    internal val addedHarvestIds: List<Long> = emptyList(),
) {
    /** The planting that undoing this puts back in the ground, or null when the action cleared none. */
    val clearedPlantingId: Long?
        get() = plantings.firstOrNull { it.before.removedDate == null && it.after.removedDate != null }?.plantingId

    companion object {
        /** An undo that changes nothing, for a test of what shows an Undo button. */
        val NOTHING = GardenUndo()
    }
}

/** A planting as it was before an action and as the action left it. */
internal data class PlantingChange(val plantingId: Long, val before: PlantingState, val after: PlantingState)

/** The fields of a planting that a reminder action, clearing or restoring can change. */
internal data class PlantingState(
    val plantedDate: LocalDate,
    val isPlanned: Boolean,
    val harvestStartedDate: LocalDate?,
    val removedDate: LocalDate?,
    val isCanceled: Boolean,
    val clearedBedName: String?,
)

internal fun PlantingEntity.toState() =
    PlantingState(plantedDate, isPlanned, harvestStartedDate, removedDate, isCanceled, clearedBedName)
