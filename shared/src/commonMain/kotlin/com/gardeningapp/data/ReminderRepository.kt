package com.gardeningapp.data

import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.SavedReminderEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/**
 * The UI's entry point for reminders; her usual timing and list are in [settings]. Every write runs in one
 * transaction and returns what it changed, for [UndoRepository.undo]. Invalid input throws [IllegalArgumentException], and an action
 * a reminder can't take in its state throws [IllegalStateException].
 */
class ReminderRepository(private val db: GardenDatabase) {
    private val reminders = db.reminderDao()
    private val plantings = db.plantingDao()

    val settings = ReminderSettings(db)

    /** Takes back what an action here did. */
    val undos = UndoRepository(db)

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
    ): GardenUndo = change {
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
    suspend fun update(reminderId: Long, draft: ReminderDraft): GardenUndo = change {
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
    suspend fun markDone(reminderIds: List<Long>, day: LocalDate, today: LocalDate): GardenUndo = change {
        require(day <= today) { "Nothing is done in the future" }
        for (id in reminderIds) {
            val reminder = requireReminder(id)
            val planting = requireActivePlanting(reminder.plantingId)
            when (reminder.type) {
                ReminderType.Plant -> {
                    check(planting.isPlanned) { "Planting ${planting.id} is already planted" }
                    movePlanted(planting, planting.copy(plantedDate = day, isPlanned = false))
                    passOver(planting.id, today)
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
    suspend fun changeDoneDay(reminderId: Long, day: LocalDate, today: LocalDate): GardenUndo = change {
        require(day <= today) { "Nothing is done in the future" }
        val reminder = requireReminder(reminderId)
        check(reminder.lastDoneDate != null) { "Reminder $reminderId was never done" }
        requireSincePlanted(requireActivePlanting(reminder.plantingId), day)
        update(ReminderSchedule.doneDayChanged(reminder, day, today))
    }

    suspend fun markNotDone(reminderId: Long): GardenUndo = change {
        val reminder = requireReminder(reminderId)
        check(reminder.isFinished) { "Reminder $reminderId isn't finished" }
        update(ReminderSchedule.markedNotDone(reminder))
    }

    /** Changes the day harvesting started, or with null takes it back. */
    suspend fun setHarvestStarted(plantingId: Long, day: LocalDate?, today: LocalDate): GardenUndo = change {
        require(day == null || day <= today) { "Harvest can't start in the future" }
        val planting = requireActivePlanting(plantingId)
        update(if (day == null) planting.copy(harvestStartedDate = null) else planting.startingHarvest(day))
    }

    /** Skips the current round of a repeating reminder. */
    suspend fun skip(reminderId: Long, today: LocalDate): GardenUndo = change {
        val reminder = requireReminder(reminderId)
        check(reminder.everyDays != null) { "Reminder $reminderId doesn't repeat" }
        val planting = requireActivePlanting(reminder.plantingId)
        update(ReminderSchedule.movedToNextRound(reminder, model(planting.id), today))
    }

    /** Removes a reminder. Harvest keeps its date and just stops reminding; a plan is canceled instead. */
    suspend fun delete(reminderId: Long): GardenUndo = change {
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
     * With [gardenId], only that garden's.
     */
    suspend fun clearEarlier(today: LocalDate, gardenId: Long? = null): GardenUndo = change {
        val usual = usualByType(reminders.getAllUsual())
        val beds = gardenId?.let { id -> db.bedDao().getAllIn(id).mapTo(mutableSetOf()) { it.id } }
        for (row in reminders.getActive()) {
            val reminder = row.toModel()
            val planting = model(requireActivePlanting(reminder.plantingId).id)
            if (beds != null && planting.bedId !in beds) continue
            val due = ReminderSchedule.dueOn(reminder, planting, today)
            if (due != null && due < today && ReminderSchedule.isListed(reminder, planting, usual, today)) {
                update(ReminderSchedule.movedToNextRound(reminder, planting, today))
            }
        }
    }

    /** Turns phone notifications for one planting on or off. Its reminders stay in To do. */
    suspend fun setNotifying(plantingId: Long, isNotifying: Boolean) = db.transaction {
        plantings.update(requireActivePlanting(plantingId).copy(isNotifying = isNotifying))
    }

    /**
     * How long after planting she last did [type] (thinned, first fertilized or started harvesting) with the same crop,
     * variety and sowing as [plantingId], or null if she never has. A planting from the same packet, or a packet of the
     * same year, counts before any other.
     */
    suspend fun lastTime(plantingId: Long, type: ReminderType): LastTime? = db.transaction {
        val planting = requireNotNull(plantings.getById(plantingId)) { "No planting with id $plantingId" }
        val variety = CropNames.key(planting.variety.orEmpty())
        val year = packetYear(planting)
        val (sameSeed, others) = plantings.getForCrop(planting.cropId)
            .filter { it.id != plantingId && !it.isCanceled && it.sowing == planting.sowing }
            .filter { CropNames.key(it.variety.orEmpty()) == variety }
            .sortedWith(compareByDescending<PlantingEntity> { it.plantedDate }.thenByDescending { it.id })
            .partition {
                val isSamePacket = planting.seedPacketId != null && it.seedPacketId == planting.seedPacketId
                isSamePacket || (year != null && packetYear(it) == year)
            }
        (sameSeed + others).firstNotNullOfOrNull { lastTimeOf(it, type) }
    }

    private suspend fun lastTimeOf(planting: PlantingEntity, type: ReminderType): LastTime? {
        val day = milestone(planting, type) ?: return null
        // A planted date corrected to after the milestone would give a negative count.
        val days = daysFrom(planting, day).takeIf { it >= 0 } ?: return null
        val removed = planting.removedDate?.takeIf { type == ReminderType.Harvest && it > day }
        return LastTime(days, removed?.let { day.daysUntil(it) })
    }

    private suspend fun packetYear(planting: PlantingEntity): Int? =
        planting.seedPacketId?.let { db.seedPacketDao().getById(it)?.year }

    private suspend fun milestone(planting: PlantingEntity, type: ReminderType): LocalDate? =
        if (type == ReminderType.Harvest) {
            listOfNotNull(planting.harvestStartedDate, db.harvestDao().firstDate(planting.id)).minOrNull()
        } else {
            reminders.getForPlanting(planting.id).firstOrNull { it.type == type }?.firstDoneDate
        }

    private suspend fun change(block: suspend ReminderChange.() -> Unit): GardenUndo = db.transaction {
        ReminderChange(db).apply { block() }.toUndo()
    }

    /** A planting as [ReminderSchedule] needs it, logged harvests included. */
    private suspend fun model(plantingId: Long): Planting =
        requireNotNull(plantings.getWithCropName(plantingId)) { "No planting with id $plantingId" }.toModel()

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

    private fun daysFrom(planting: PlantingEntity, date: LocalDate): Int = planting.plantedDate.daysUntil(date)

    companion object {
        /** Longest custom title, in code points. */
        const val MAX_TITLE_LENGTH = 60
        val EVERY_DAYS = 1..999
    }
}

internal fun cleanReminderTitle(title: String?): String {
    val clean = CropNames.clean(title.orEmpty())
    require(clean.isNotEmpty()) { "A custom reminder needs a title" }
    require(clean.codePointLength() <= ReminderRepository.MAX_TITLE_LENGTH) { "Title is too long" }
    return clean
}
