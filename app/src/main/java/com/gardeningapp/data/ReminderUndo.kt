package com.gardeningapp.data

import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.ReminderEntity
import com.gardeningapp.data.entity.SavedReminderEntity
import com.gardeningapp.data.entity.UsualReminderEntity
import java.time.LocalDate

/**
 * What one action changed, to take it back with [ReminderRepository.undo]: the reminder rows as they were, the ones
 * it added, the plantings whose dates or flags it changed, a usual timing (null meaning there was no row), and
 * entries of her list that it removed or added.
 */
class ReminderUndo internal constructor(
    internal val reminders: List<ReminderEntity> = emptyList(),
    internal val addedReminderIds: List<Long> = emptyList(),
    internal val plantings: List<PlantingChange> = emptyList(),
    internal val usual: Map<ReminderType, UsualReminderEntity?> = emptyMap(),
    internal val saved: List<SavedReminderEntity> = emptyList(),
    internal val addedSavedIds: List<Long> = emptyList(),
)

/** A planting as it was before an action and as the action left it. */
internal data class PlantingChange(val plantingId: Long, val before: PlantingState, val after: PlantingState)

/** The fields of a planting that a reminder action or canceling a plan can change. */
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
