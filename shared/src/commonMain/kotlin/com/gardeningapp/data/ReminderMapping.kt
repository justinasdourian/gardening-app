package com.gardeningapp.data

import com.gardeningapp.data.entity.ReminderEntity
import com.gardeningapp.data.entity.SavedReminderEntity
import com.gardeningapp.data.entity.UsualReminderEntity

internal fun ReminderEntity.toModel() = Reminder(
    id = id,
    plantingId = plantingId,
    type = type,
    title = title,
    savedReminderId = savedReminderId,
    dueDate = dueDate,
    isFixedDate = isFixedDate,
    everyDays = everyDays,
    untilDate = untilDate,
    startingDays = startingDays,
    source = source,
    daysBefore = daysBefore,
    firstDoneDate = firstDoneDate,
    lastDoneDate = lastDoneDate,
    isFinished = isFinished,
    isDismissed = isDismissed,
    isReminding = isReminding,
    isKept = isKept,
)

/** The model leaves out the row's `uid`, so the caller says which row this is. */
internal fun Reminder.toEntity(uid: String) = ReminderEntity(
    uid = uid,
    id = id,
    plantingId = plantingId,
    type = type,
    title = title,
    savedReminderId = savedReminderId,
    dueDate = dueDate,
    isFixedDate = isFixedDate,
    everyDays = everyDays,
    untilDate = untilDate,
    startingDays = startingDays,
    source = source,
    daysBefore = daysBefore,
    firstDoneDate = firstDoneDate,
    lastDoneDate = lastDoneDate,
    isFinished = isFinished,
    isDismissed = isDismissed,
    isReminding = isReminding,
    isKept = isKept,
)

internal fun UsualReminderEntity.toModel() = UsualReminder(type, isOn, days, everyDays)

internal fun UsualReminder.toEntity() = UsualReminderEntity(type, isOn, days, everyDays)

internal fun SavedReminderEntity.toModel() = SavedReminder(id, title, days, everyDays)

/** Every built-in type's usual timing, with the app's default where she has none. */
internal fun usualByType(rows: List<UsualReminderEntity>): Map<ReminderType, UsualReminder> {
    val saved = rows.associate { it.type to it.toModel() }
    return ReminderType.entries
        .filter { it != ReminderType.Custom }
        .associateWith { saved[it] ?: UsualReminder.default(it) }
}
