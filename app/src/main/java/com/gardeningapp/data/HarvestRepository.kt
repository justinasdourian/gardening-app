package com.gardeningapp.data

import androidx.room.withTransaction
import com.gardeningapp.data.entity.HarvestEntity
import com.gardeningapp.data.entity.PlantingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * The UI's entry point for the harvest log. Every write runs in one transaction and returns what it changed, for
 * [UndoRepository.undo]. A day or details that break the rules throw [IllegalArgumentException], and a planting that
 * can't take the action throws [IllegalStateException].
 */
class HarvestRepository(private val db: GardenDatabase) {
    private val harvests = db.harvestDao()
    private val plantings = db.plantingDao()
    private val clearing = PlantingClearing(db)

    /** A planting's harvests, oldest first, updated live. */
    fun observeForPlanting(plantingId: Long): Flow<List<Harvest>> =
        harvests.observeForPlanting(plantingId).map { rows -> rows.map { it.toModel() } }

    /** The harvests of the plantings still in the ground by planting, each oldest first, updated live. */
    fun observeActive(): Flow<Map<Long, List<Harvest>>> =
        harvests.observeActive().map { rows -> rows.map { it.toModel() }.groupBy { it.plantingId } }

    /**
     * What to play for the newest harvest on a phone with this [seed], or null when none are logged. Harvests count
     * in the order she logged them, whatever days she gave them.
     */
    suspend fun latestCelebration(seed: Long): HarvestCelebration? = db.withTransaction {
        val place = harvests.count().takeIf { it > 0 } ?: return@withTransaction null
        val play = harvestPlayAt(place, seed)
        val drawn = if (play is HarvestPlay.Basket) play.number else 1
        HarvestCelebration(play, harvests.latestCrops(drawn).asReversed())
    }

    /** Logs a picking of a planting that is in the ground, on a [date] from its planting to [today]. */
    suspend fun log(plantingId: Long, date: LocalDate, details: String?, today: LocalDate): GardenUndo =
        db.withTransaction {
            GardenUndo(addedHarvestIds = listOf(insert(plantingId, date, details, today)))
        }

    /** Logs a picking and clears the planting that day, keeping its notes. No later harvest may be logged. */
    suspend fun logAndClear(plantingId: Long, date: LocalDate, details: String?, today: LocalDate): GardenUndo =
        db.withTransaction {
            val id = insert(plantingId, date, details, today)
            val cleared = clearing.clear(plantingId, date, requirePlanting(plantingId).notes)
            GardenUndo(plantings = cleared.plantings, addedHarvestIds = listOf(id))
        }

    /** Changes a harvest, of a cleared planting too. The day runs from planting to [today] or the day it came out. */
    suspend fun edit(harvestId: Long, date: LocalDate, details: String?, today: LocalDate): GardenUndo =
        db.withTransaction {
            val old = requireHarvest(harvestId)
            requireDay(requirePlanting(old.plantingId), date, today)
            harvests.update(old.copy(date = date, details = cleanNotes(details)))
            GardenUndo(editedHarvests = listOf(old))
        }

    suspend fun delete(harvestId: Long): GardenUndo = db.withTransaction {
        val old = requireHarvest(harvestId)
        harvests.delete(harvestId)
        GardenUndo(harvests = listOf(old))
    }

    private suspend fun insert(plantingId: Long, date: LocalDate, details: String?, today: LocalDate): Long {
        val planting = requirePlanting(plantingId)
        check(planting.removedDate == null) { "Planting $plantingId was cleared" }
        check(!planting.isPlanned) { "Planting $plantingId isn't planted yet" }
        requireDay(planting, date, today)
        return harvests.insert(HarvestEntity(plantingId = plantingId, date = date, details = cleanNotes(details)))
    }

    private fun requireDay(planting: PlantingEntity, date: LocalDate, today: LocalDate) {
        require(date >= planting.plantedDate) { "A harvest can't be before planting" }
        require(date <= (planting.removedDate ?: today)) { "A harvest can't be after today or the day it came out" }
    }

    private suspend fun requireHarvest(id: Long): HarvestEntity =
        requireNotNull(harvests.getById(id)) { "No harvest with id $id" }

    private suspend fun requirePlanting(id: Long): PlantingEntity =
        requireNotNull(plantings.getById(id)) { "No planting with id $id" }

    private fun HarvestEntity.toModel() = Harvest(id, plantingId, date, details)
}
