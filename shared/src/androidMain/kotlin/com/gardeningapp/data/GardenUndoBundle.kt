package com.gardeningapp.data

import android.os.Bundle
import com.gardeningapp.data.entity.ReminderEntity
import kotlinx.datetime.LocalDate

/**
 * An undo as intent extras, so a notification's Undo button still works after the app's process has ended. Holds what
 * marking a reminder done can change: reminders and planting dates.
 */
fun GardenUndo.toBundle(): Bundle {
    check(usual.isEmpty() && saved.isEmpty() && addedSavedIds.isEmpty()) { "Only a done reminder's undo travels" }
    check(harvests.isEmpty() && addedHarvestIds.isEmpty()) { "A notification never changes harvests" }
    return Bundle().also { bundle ->
        bundle.putParcelableArrayList(REMINDERS, ArrayList(reminders.map { it.toBundle() }))
        bundle.putLongArray(ADDED, addedReminderIds.toLongArray())
        bundle.putParcelableArrayList(PLANTINGS, ArrayList(plantings.map { it.toBundle() }))
    }
}

fun Bundle.toGardenUndo(): GardenUndo = GardenUndo(
    reminders = bundles(REMINDERS).map { it.toReminderEntity() },
    addedReminderIds = getLongArray(ADDED)?.toList().orEmpty(),
    plantings = bundles(PLANTINGS).map {
        PlantingChange(it.getLong("id"), it.state("before"), it.state("after"))
    },
)

private const val REMINDERS = "reminders"
private const val ADDED = "added"
private const val PLANTINGS = "plantings"

// The type-safe getParcelableArrayList needs API 33.
@Suppress("DEPRECATION")
private fun Bundle.bundles(key: String): List<Bundle> = getParcelableArrayList<Bundle>(key).orEmpty()

private fun Bundle.date(key: String): LocalDate? = getString(key)?.let(LocalDate::parse)

private fun Bundle.intOrNull(key: String): Int? = if (containsKey(key)) getInt(key) else null

private fun ReminderEntity.toBundle() = Bundle().also { b ->
    b.putLong("id", id)
    b.putLong("plantingId", plantingId)
    b.putString("type", type.stored)
    b.putString("title", title)
    savedReminderId?.let { b.putLong("savedReminderId", it) }
    b.putString("dueDate", dueDate?.toString())
    b.putBoolean("isFixedDate", isFixedDate)
    everyDays?.let { b.putInt("everyDays", it) }
    b.putString("untilDate", untilDate?.toString())
    startingDays?.let { b.putInt("startingDays", it) }
    b.putString("source", source.stored)
    b.putInt("daysBefore", daysBefore)
    b.putString("firstDoneDate", firstDoneDate?.toString())
    b.putString("lastDoneDate", lastDoneDate?.toString())
    b.putBoolean("isFinished", isFinished)
    b.putBoolean("isDismissed", isDismissed)
    b.putBoolean("isReminding", isReminding)
    b.putBoolean("isKept", isKept)
    b.putString("uid", uid)
}

private fun Bundle.toReminderEntity(): ReminderEntity {
    val converters = Converters()
    return ReminderEntity(
        id = getLong("id"),
        plantingId = getLong("plantingId"),
        type = requireNotNull(converters.textToReminderType(getString("type"))) { "No type" },
        title = getString("title"),
        savedReminderId = if (containsKey("savedReminderId")) getLong("savedReminderId") else null,
        dueDate = date("dueDate"),
        isFixedDate = getBoolean("isFixedDate"),
        everyDays = intOrNull("everyDays"),
        untilDate = date("untilDate"),
        startingDays = intOrNull("startingDays"),
        source = requireNotNull(converters.textToReminderSource(getString("source"))) { "No source" },
        daysBefore = getInt("daysBefore"),
        firstDoneDate = date("firstDoneDate"),
        lastDoneDate = date("lastDoneDate"),
        isFinished = getBoolean("isFinished"),
        isDismissed = getBoolean("isDismissed"),
        isReminding = getBoolean("isReminding"),
        isKept = getBoolean("isKept"),
        // A notification posted before rows had one is filled in by UndoRepository.
        uid = getString("uid").orEmpty(),
    )
}

private fun PlantingChange.toBundle() = Bundle().also {
    it.putLong("id", plantingId)
    it.putBundle("before", before.toBundle())
    it.putBundle("after", after.toBundle())
}

private fun PlantingState.toBundle() = Bundle().also { b ->
    b.putString("plantedDate", plantedDate.toString())
    b.putBoolean("isPlanned", isPlanned)
    b.putString("harvestStartedDate", harvestStartedDate?.toString())
    b.putString("removedDate", removedDate?.toString())
    b.putBoolean("isCanceled", isCanceled)
    b.putString("clearedBedName", clearedBedName)
    b.putString("suggestedZone", suggestedZone)
}

private fun Bundle.state(key: String): PlantingState {
    val b = requireNotNull(getBundle(key)) { "No planting state" }
    return PlantingState(
        plantedDate = requireNotNull(b.date("plantedDate")) { "No planted date" },
        isPlanned = b.getBoolean("isPlanned"),
        harvestStartedDate = b.date("harvestStartedDate"),
        removedDate = b.date("removedDate"),
        isCanceled = b.getBoolean("isCanceled"),
        clearedBedName = b.getString("clearedBedName"),
        suggestedZone = b.getString("suggestedZone"),
    )
}
