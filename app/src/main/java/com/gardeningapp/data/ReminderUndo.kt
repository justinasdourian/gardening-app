package com.gardeningapp.data

import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.ReminderEntity
import com.gardeningapp.data.entity.SavedReminderEntity
import com.gardeningapp.data.entity.UsualReminderEntity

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
internal data class PlantingChange(val before: PlantingEntity, val after: PlantingEntity)
