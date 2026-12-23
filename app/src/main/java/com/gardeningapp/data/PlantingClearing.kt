package com.gardeningapp.data

import com.gardeningapp.data.entity.PlantingEntity
import java.time.LocalDate

/**
 * Taking a planting out of the ground and putting it back: clearing, canceling a plan and restoring. Call it inside the
 * caller's transaction.
 */
internal class PlantingClearing(private val db: GardenDatabase) {
    private val plantings = db.plantingDao()

    /**
     * Records that the crop came out on [removedDate], keeping [notes] and the bed's name as it is now.
     *
     * @throws IllegalArgumentException when the day is before planting, before a logged harvest or before the day she
     * tapped Start harvest.
     * @throws IllegalStateException when the planting is planned or already cleared.
     */
    suspend fun clear(plantingId: Long, removedDate: LocalDate, notes: String?): GardenUndo {
        val existing = requirePlanting(plantingId)
        require(existing.removedDate == null) { "Planting $plantingId is already cleared" }
        check(!existing.isPlanned) { "Cancel the plan instead" }
        require(removedDate >= existing.plantedDate) { "Removed date can't be before planted date" }
        val lastHarvest = db.harvestDao().lastDate(plantingId)
        require(lastHarvest == null || removedDate >= lastHarvest) { "Removed date can't be before a harvest" }
        val started = existing.harvestStartedDate
        require(started == null || removedDate >= started) { "Removed date can't be before the harvest started" }
        return remove(existing, existing.copy(removedDate = removedDate, notes = cleanNotes(notes)))
    }

    /** Cancels a planned planting: it is cleared on its planned date and flagged as canceled. */
    suspend fun cancelPlan(plantingId: Long): GardenUndo {
        val existing = requirePlanting(plantingId)
        check(existing.removedDate == null && existing.isPlanned) { "Planting $plantingId isn't planned" }
        return remove(existing, existing.copy(removedDate = existing.plantedDate, isCanceled = true))
    }

    /**
     * Puts a cleared or canceled planting back on its ground, with its reminders following the packet as it is now.
     *
     * @throws AreaOverlapException when something growing or planned is on that ground.
     * @throws IllegalStateException when it isn't cleared, or its bed was removed.
     */
    suspend fun restore(plantingId: Long): GardenUndo {
        val existing = requirePlanting(plantingId)
        check(existing.removedDate != null) { "Planting $plantingId isn't cleared" }
        requireOpenGround(existing)
        val restored = existing.copy(removedDate = null, isCanceled = false, clearedBedName = null)
        plantings.update(restored)
        return GardenUndo(
            reminders = PlantingReminders(db).onRestored(restored),
            plantings = listOf(PlantingChange(plantingId, existing.toState(), restored.toState())),
        )
    }

    private suspend fun remove(existing: PlantingEntity, removed: PlantingEntity): GardenUndo {
        val bed = requireNotNull(db.bedDao().getById(existing.bedId)) { "No bed with id ${existing.bedId}" }
        val cleared = removed.copy(clearedBedName = bed.name)
        plantings.update(cleared)
        return GardenUndo(plantings = listOf(PlantingChange(existing.id, existing.toState(), cleared.toState())))
    }

    private suspend fun requireOpenGround(planting: PlantingEntity) {
        val bed = db.bedDao().getById(planting.bedId)
        check(bed != null && bed.archivedDate == null) { "Bed ${planting.bedId} was removed" }
        val taken = plantings.getActiveInBed(planting.bedId).filter { BedAreas.overlaps(it.area, planting.area) }
        if (taken.isNotEmpty()) throw AreaOverlapException(taken.map { it.id })
    }

    private suspend fun requirePlanting(id: Long): PlantingEntity =
        requireNotNull(plantings.getById(id)) { "No planting with id $id" }
}
