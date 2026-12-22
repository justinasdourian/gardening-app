package com.gardeningapp.data

import androidx.room.withTransaction
import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.SavedReminderEntity
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The UI's entry point for reminders; her usual timing and list are in [settings]. Every write runs in one
 * transaction and returns what it changed, for [undo]. Invalid input throws [IllegalArgumentException], and an action
 * a reminder can't take in its state throws [IllegalStateException].
 */
class ReminderRepository(private val db: GardenDatabase) {
    private val reminders = db.reminderDao()
    private val plantings = db.plantingDao()

    val settings = ReminderSettings(db)

    /** The reminders of every planting still in a bed, listed or not, updated live. */
    fun observeReminders(): Flow<List<Reminder>> = reminders.observeActive().map { rows -> rows.map { it.toModel() } }

    /**
     * Adds a reminder to a planting. A built-in type it already has, hidden or not, takes the draft instead. A custom
     * reminder that isn't from [savedReminderId] is saved to her list too.
     */
    suspend fun add(
        plantingId: Long,
        type: ReminderType,
        draft: ReminderDraft,
        savedReminderId: Long? = null,
    ): ReminderUndo = change {
        val planting = requireActivePlanting(plantingId)
        require(type != ReminderType.Plant) { "A planned planting already has Plant" }
        val days = draft.dueDate?.let { daysFrom(planting, it) }
        if (type == ReminderType.Custom) {
            val title = cleanReminderTitle(draft.title)
            val savedId = savedReminderId ?: insert(
                SavedReminderEntity(title = title, days = days?.coerceAtLeast(0) ?: 0, everyDays = draft.everyDays),
            )
            val blank = Reminder(plantingId = plantingId, type = type, source = ReminderSource.Her)
            insert(blank.copy(savedReminderId = savedId, startingDays = days).with(draft).copy(title = title))
        } else {
            val existing = reminders.getForPlanting(plantingId).firstOrNull { it.type == type }?.toModel()
            val blank = existing
                ?: Reminder(plantingId = plantingId, type = type, startingDays = days, source = ReminderSource.Her)
            val added = blank.with(draft).copy(isKept = true, isReminding = true, isFinished = false)
            if (existing == null) insert(added) else update(added.copy(isDismissed = false))
        }
    }

    /**
     * Saves her edits. A new date on Plant moves the planned planting, and everything counted from its date, with it.
     */
    suspend fun update(reminderId: Long, draft: ReminderDraft): ReminderUndo = change {
        val reminder = requireReminder(reminderId)
        val planting = requireActivePlanting(reminder.plantingId)
        if (reminder.type == ReminderType.Plant) {
            check(planting.isPlanned) { "Planting ${planting.id} is in the ground" }
            val date = requireNotNull(draft.dueDate) { "A plan needs a date" }
            movePlanted(planting, planting.copy(plantedDate = date))
            return@change
        }
        // Saving brings back a reminder that Clear reminders took out, even when only its last day changed.
        var edited = reminder.with(draft).copy(isDismissed = false)
        if (reminder.type == ReminderType.Custom) edited = edited.copy(title = cleanReminderTitle(draft.title))
        if (edited.dueDate != reminder.dueDate) {
            edited = edited.copy(isFinished = false)
            if (reminder.startingDays == null) {
                val days = edited.dueDate?.let { daysFrom(planting, it) }
                edited = edited.copy(startingDays = days, source = ReminderSource.Her)
            }
        }
        val usual = usualByType(reminders.getAllUsual())
        if (!ReminderSchedule.isOn(edited, usual)) edited = edited.copy(isKept = true)
        update(edited)
    }

    /**
     * Marks [reminderIds] done on [day]: a plan is planted, a harvest starts, and anything else is finished or moves
     * to its next round.
     */
    suspend fun markDone(reminderIds: List<Long>, day: LocalDate, today: LocalDate): ReminderUndo = change {
        require(day <= today) { "Nothing is done in the future" }
        for (id in reminderIds) {
            val reminder = requireReminder(id)
            val planting = requireActivePlanting(reminder.plantingId)
            when (reminder.type) {
                ReminderType.Plant -> {
                    check(planting.isPlanned) { "Planting ${planting.id} is already planted" }
                    movePlanted(planting, planting.copy(plantedDate = day, isPlanned = false))
                }

                ReminderType.Harvest -> update(planting.startingHarvest(day))

                else -> {
                    requireSincePlanted(planting, day)
                    update(ReminderSchedule.markedDone(reminder, day, today))
                }
            }
        }
    }

    /** Corrects the day a reminder was last done. A repeat counts again from it. */
    suspend fun changeDoneDay(reminderId: Long, day: LocalDate, today: LocalDate): ReminderUndo = change {
        require(day <= today) { "Nothing is done in the future" }
        val reminder = requireReminder(reminderId)
        check(reminder.lastDoneDate != null) { "Reminder $reminderId was never done" }
        requireSincePlanted(requireActivePlanting(reminder.plantingId), day)
        update(ReminderSchedule.doneDayChanged(reminder, day, today))
    }

    suspend fun markNotDone(reminderId: Long): ReminderUndo = change {
        val reminder = requireReminder(reminderId)
        check(reminder.isFinished) { "Reminder $reminderId isn't finished" }
        update(ReminderSchedule.markedNotDone(reminder))
    }

    /** Changes the day harvesting started, or with null takes it back. */
    suspend fun setHarvestStarted(plantingId: Long, day: LocalDate?, today: LocalDate): ReminderUndo = change {
        require(day == null || day <= today) { "Harvest can't start in the future" }
        val planting = requireActivePlanting(plantingId)
        update(if (day == null) planting.copy(harvestStartedDate = null) else planting.startingHarvest(day))
    }

    /** Skips the current round of a repeating reminder. */
    suspend fun skip(reminderId: Long, today: LocalDate): ReminderUndo = change {
        val reminder = requireReminder(reminderId)
        check(reminder.everyDays != null) { "Reminder $reminderId doesn't repeat" }
        val planting = requireActivePlanting(reminder.plantingId)
        update(ReminderSchedule.movedToNextRound(reminder, planting.toSchedulePlanting(), today))
    }

    /** Removes a reminder. Harvest keeps its date and just stops reminding; a plan is canceled instead. */
    suspend fun delete(reminderId: Long): ReminderUndo = change {
        val reminder = requireReminder(reminderId)
        check(reminder.type != ReminderType.Plant) { "Cancel the plan instead" }
        if (reminder.type == ReminderType.Harvest) {
            update(reminder.copy(isReminding = false))
        } else {
            delete(reminderId)
        }
    }

    /**
     * Empties Earlier in To do as of [today]: repeats move to their next round and the rest are dismissed. Nothing is
     * marked done.
     */
    suspend fun clearEarlier(today: LocalDate): ReminderUndo = change {
        val usual = usualByType(reminders.getAllUsual())
        for (row in reminders.getActive()) {
            val reminder = row.toModel()
            val planting = requireActivePlanting(reminder.plantingId).toSchedulePlanting()
            val due = ReminderSchedule.dueOn(reminder, planting, today)
            if (due != null && due < today && ReminderSchedule.isListed(reminder, planting, usual, today)) {
                update(ReminderSchedule.movedToNextRound(reminder, planting, today))
            }
        }
    }

    /** Turns phone notifications for one planting on or off. Its reminders stay in To do. */
    suspend fun setNotifying(plantingId: Long, isNotifying: Boolean) = db.withTransaction {
        plantings.update(requireActivePlanting(plantingId).copy(isNotifying = isNotifying))
    }

    /**
     * How many days after planting she last did [type] (thinned, first fertilized or started harvesting) with the same
     * crop, variety and sowing as [plantingId], or null if she never has.
     */
    suspend fun lastTime(plantingId: Long, type: ReminderType): Int? = db.withTransaction {
        val planting = requireNotNull(plantings.getById(plantingId)) { "No planting with id $plantingId" }
        val variety = CropNames.key(planting.variety.orEmpty())
        plantings.getForCrop(planting.cropId)
            .filter { it.id != plantingId && !it.isCanceled && it.sowing == planting.sowing }
            .filter { CropNames.key(it.variety.orEmpty()) == variety }
            .sortedWith(compareByDescending<PlantingEntity> { it.plantedDate }.thenByDescending { it.id })
            // A planted date corrected to after the milestone would give a negative count.
            .firstNotNullOfOrNull { other -> milestone(other, type)?.let { daysFrom(other, it) }?.takeIf { it >= 0 } }
    }

    /**
     * Takes back one action: the reminders, usual timing, list entries and planting dates it changed.
     *
     * @throws AreaOverlapException when it would bring back a canceled plan and something else is on that ground now.
     * @throws IllegalStateException when the planting was cleared since, or a canceled plan's bed was removed. Nothing
     * changes.
     */
    suspend fun undo(undo: ReminderUndo) = db.withTransaction {
        for (change in undo.plantings) restore(change)
        for (id in undo.addedReminderIds) reminders.delete(id)
        for (id in undo.addedSavedIds) reminders.deleteSaved(id)
        for (saved in undo.saved) reminders.upsertSaved(saved)
        for (reminder in undo.reminders) {
            // Its list entry may have been deleted since.
            val savedId = reminder.savedReminderId?.takeIf { reminders.getSaved(it) != null }
            reminders.upsert(reminder.copy(savedReminderId = savedId))
        }
        for ((type, usual) in undo.usual) {
            if (usual == null) reminders.deleteUsual(type) else reminders.upsertUsual(usual)
        }
    }

    /** Puts back only what the action changed, so later edits and clearing survive an Undo. */
    private suspend fun restore(change: PlantingChange) {
        val (plantingId, old, new) = change
        val current = requireNotNull(plantings.getById(plantingId)) { "No planting with id $plantingId" }
        val isCancel = new.isCanceled && !old.isCanceled
        if (isCancel) requireOpenGround(current) else check(current.removedDate == null) { "Planting was cleared" }
        var restored = current
        if (new.plantedDate != old.plantedDate) restored = restored.copy(plantedDate = old.plantedDate)
        if (new.isPlanned != old.isPlanned) restored = restored.copy(isPlanned = old.isPlanned)
        if (new.harvestStartedDate != old.harvestStartedDate) {
            restored = restored.copy(harvestStartedDate = old.harvestStartedDate)
        }
        if (isCancel) {
            restored = restored.copy(
                removedDate = old.removedDate,
                isCanceled = old.isCanceled,
                clearedBedName = old.clearedBedName,
            )
        }
        plantings.update(restored)
    }

    private suspend fun requireOpenGround(planting: PlantingEntity) {
        val bed = db.bedDao().getById(planting.bedId)
        check(bed != null && bed.archivedDate == null) { "Bed ${planting.bedId} was removed" }
        val taken = plantings.getActiveInBed(planting.bedId).filter { BedAreas.overlaps(it.area, planting.area) }
        if (taken.isNotEmpty()) throw AreaOverlapException(taken.map { it.id })
    }

    private suspend fun milestone(planting: PlantingEntity, type: ReminderType): LocalDate? =
        if (type == ReminderType.Harvest) {
            planting.harvestStartedDate
        } else {
            reminders.getForPlanting(planting.id).firstOrNull { it.type == type }?.firstDoneDate
        }

    private suspend fun change(block: suspend ReminderChange.() -> Unit): ReminderUndo = db.withTransaction {
        ReminderChange(db).apply { block() }.toUndo()
    }

    private suspend fun requireReminder(id: Long): Reminder =
        requireNotNull(reminders.getById(id)) { "No reminder with id $id" }.toModel()

    private suspend fun requireActivePlanting(id: Long): PlantingEntity {
        val planting = requireNotNull(plantings.getById(id)) { "No planting with id $id" }
        check(planting.removedDate == null) { "Planting $id was cleared" }
        return planting
    }

    private fun requireSincePlanted(planting: PlantingEntity, day: LocalDate) {
        check(!planting.isPlanned) { "Planting ${planting.id} isn't planted yet" }
        require(day >= planting.plantedDate) { "Day can't be before the planted date" }
    }

    private fun PlantingEntity.startingHarvest(day: LocalDate): PlantingEntity {
        requireSincePlanted(this, day)
        return copy(harvestStartedDate = day)
    }

    private fun Reminder.with(draft: ReminderDraft): Reminder {
        requireValidTiming(draft)
        require(type == ReminderType.Harvest || draft.dueDate != null) { "A $type reminder needs a date" }
        return copy(
            dueDate = draft.dueDate,
            everyDays = draft.everyDays,
            untilDate = draft.untilDate.takeIf { draft.everyDays != null },
            isFixedDate = type == ReminderType.Custom && draft.isFixedDate,
            isReminding = type != ReminderType.Harvest || draft.isReminding,
        )
    }

    private fun requireValidTiming(draft: ReminderDraft) {
        require(draft.everyDays == null || draft.everyDays in EVERY_DAYS) { "A repeat is every $EVERY_DAYS days" }
        val until = draft.untilDate.takeIf { draft.everyDays != null }
        require(until == null || (draft.dueDate != null && until >= draft.dueDate)) { "A repeat ends after it starts" }
    }

    private fun daysFrom(planting: PlantingEntity, date: LocalDate): Int =
        ChronoUnit.DAYS.between(planting.plantedDate, date).toInt()

    companion object {
        /** Longest custom title, in code points. */
        const val MAX_TITLE_LENGTH = 60
        val EVERY_DAYS = 1..999
    }
}

internal fun cleanReminderTitle(title: String?): String {
    val clean = CropNames.clean(title.orEmpty())
    require(clean.isNotEmpty()) { "A custom reminder needs a title" }
    require(clean.codePointCount(0, clean.length) <= ReminderRepository.MAX_TITLE_LENGTH) { "Title is too long" }
    return clean
}
