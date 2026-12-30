package com.gardeningapp.data

import com.gardeningapp.data.entity.PlantingEntity

/** Takes back one action, whichever repository made it. */
class UndoRepository(private val db: GardenDatabase) {
    private val reminders = db.reminderDao()
    private val plantings = db.plantingDao()
    private val harvests = db.harvestDao()
    private val clearing = PlantingClearing(db)

    /**
     * Restores what the action changed: reminders, usual timing, list entries, harvests, and planting dates and flags.
     *
     * @throws AreaOverlapException when it would bring back a cleared planting and something else is on that ground.
     * @throws IllegalStateException when the planting was cleared or deleted since, its bed was removed, or a harvest would no
     * longer fall between planting and clearing. Nothing changes.
     */
    suspend fun undo(undo: GardenUndo) = db.transaction {
        requirePlantings(undo)
        for (change in undo.plantings) restore(change)
        restoreHarvests(undo)
        for (id in undo.addedReminderIds) reminders.delete(id)
        for (id in undo.addedSavedIds) reminders.deleteSaved(id)
        for (saved in undo.saved) reminders.upsertSaved(saved)
        for (reminder in undo.reminders) {
            // Its list entry may have been deleted since.
            val savedId = reminder.savedReminderId?.takeIf { reminders.getSaved(it) != null }
            val uid = reminder.uid.ifEmpty { reminders.getById(reminder.id)?.uid ?: newUid() }
            reminders.upsert(reminder.copy(savedReminderId = savedId, uid = uid))
        }
        for ((type, usual) in undo.usual) {
            if (usual == null) reminders.deleteUsual(type) else reminders.upsertUsual(usual)
        }
    }

    /** A planting can be deleted with its garden's history, or by a change from another phone. */
    private suspend fun requirePlantings(undo: GardenUndo) {
        val needed = undo.plantings.map { it.plantingId } + undo.reminders.map { it.plantingId } +
            undo.harvests.map { it.plantingId }
        for (id in needed.distinct()) checkNotNull(plantings.getById(id)) { "Planting $id was deleted" }
    }

    /** Puts back only what the action changed, so later edits and clearing survive an Undo. */
    private suspend fun restore(change: PlantingChange) {
        val (plantingId, old, new) = change
        // The only two ways a cleared planting comes back: the clear's own Undo, and "Undo clear".
        val wasClearing = old.removedDate == null && new.removedDate != null
        if (wasClearing) clearing.restore(plantingId)
        val current = requireNotNull(plantings.getById(plantingId)) { "No planting with id $plantingId" }
        check(wasClearing || current.removedDate == null) { "Planting was cleared" }
        requireUnchangedSince(current, change)
        var restored = current
        if (new.plantedDate != old.plantedDate) restored = restored.copy(plantedDate = old.plantedDate)
        if (new.isPlanned != old.isPlanned) restored = restored.copy(isPlanned = old.isPlanned)
        if (new.harvestStartedDate != old.harvestStartedDate) {
            restored = restored.copy(harvestStartedDate = old.harvestStartedDate)
        }
        if (new.suggestedZone != old.suggestedZone) restored = restored.copy(suggestedZone = old.suggestedZone)
        if (old.removedDate != null && new.removedDate == null) restored = clearedAgain(restored, old)
        if (restored != current) plantings.update(restored)
    }

    /**
     * Checks that putting back the planted date, planned state or harvest start still fits what was recorded since: a
     * plan can't have a harvest or a harvest start, and neither can fall before the planted date.
     */
    private suspend fun requireUnchangedSince(current: PlantingEntity, change: PlantingChange) {
        val (plantingId, old, new) = change
        val isStartRestored = old.harvestStartedDate != new.harvestStartedDate
        if (old.plantedDate == new.plantedDate && old.isPlanned == new.isPlanned && !isStartRestored) return
        val planted = if (new.plantedDate != old.plantedDate) old.plantedDate else current.plantedDate
        val isPlanned = if (new.isPlanned != old.isPlanned) old.isPlanned else current.isPlanned
        val starts = listOfNotNull(
            harvests.firstDate(plantingId),
            if (isStartRestored) old.harvestStartedDate else current.harvestStartedDate,
        )
        check(starts.isEmpty() || (!isPlanned && starts.all { it >= planted })) {
            "Planting $plantingId has been harvested since"
        }
    }

    /** Takes back an "Undo clear". */
    private suspend fun clearedAgain(planting: PlantingEntity, old: PlantingState): PlantingEntity {
        val removed = requireNotNull(old.removedDate) { "It was cleared" }
        val lastHarvest = harvests.lastDate(planting.id)
        val earliest = earliestClearDate(planting.plantedDate, lastHarvest, planting.harvestStartedDate)
        check(removed >= earliest) {
            "Planting ${planting.id} has changed since"
        }
        return planting.copy(removedDate = removed, isCanceled = old.isCanceled, clearedBedName = old.clearedBedName)
    }

    private suspend fun restoreHarvests(undo: GardenUndo) {
        for (id in undo.addedHarvestIds) harvests.delete(id)
        val edited = undo.editedHarvests.filter { harvests.getById(it.id) != null }
        for (harvest in undo.harvests + edited) {
            val planting = requireNotNull(plantings.getById(harvest.plantingId)) { "No planting" }
            val removed = planting.removedDate
            check(harvest.date >= planting.plantedDate && (removed == null || harvest.date <= removed)) {
                "Harvest no longer fits planting ${planting.id}"
            }
            harvests.upsert(harvest)
        }
    }
}
