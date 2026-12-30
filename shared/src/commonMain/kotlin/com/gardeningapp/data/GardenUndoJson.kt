package com.gardeningapp.data

import com.gardeningapp.data.entity.ReminderEntity
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * An undo as text, so an iPhone notification's Undo button still works after the app has closed. Holds what marking
 * a reminder done can change: reminders and planting dates.
 */
fun GardenUndo.toJson(): String {
    check(usual.isEmpty() && saved.isEmpty() && addedSavedIds.isEmpty()) { "Only a done reminder's undo travels" }
    check(harvests.isEmpty() && addedHarvestIds.isEmpty()) { "A notification never changes harvests" }
    return buildJsonObject {
        put(REMINDERS, JsonArray(reminders.map { it.toJsonObject() }))
        putJsonArray(ADDED) { addedReminderIds.forEach { add(it) } }
        put(
            PLANTINGS,
            buildJsonArray {
                plantings.forEach { change ->
                    add(
                        buildJsonObject {
                            put("id", change.plantingId)
                            putJsonObject("before") { putState(change.before) }
                            putJsonObject("after") { putState(change.after) }
                        },
                    )
                }
            },
        )
    }.toString()
}

/** Reads back what [toJson] wrote. */
fun gardenUndoFromJson(json: String): GardenUndo {
    val undo = Json.parseToJsonElement(json).jsonObject
    return GardenUndo(
        reminders = undo.objects(REMINDERS).map { it.toReminderEntity() },
        addedReminderIds = undo.getValue(ADDED).jsonArray.map { it.jsonPrimitive.content.toLong() },
        plantings = undo.objects(PLANTINGS).map {
            PlantingChange(it.required("id") { value -> value.longOrNull }, it.state("before"), it.state("after"))
        },
    )
}

private const val REMINDERS = "reminders"
private const val ADDED = "added"
private const val PLANTINGS = "plantings"

private fun ReminderEntity.toJsonObject() = buildJsonObject {
    put("id", id)
    put("plantingId", plantingId)
    put("type", type.stored)
    put("title", title)
    put("savedReminderId", savedReminderId)
    put("dueDate", dueDate?.toString())
    put("isFixedDate", isFixedDate)
    put("everyDays", everyDays)
    put("untilDate", untilDate?.toString())
    put("startingDays", startingDays)
    put("source", source.stored)
    put("daysBefore", daysBefore)
    put("firstDoneDate", firstDoneDate?.toString())
    put("lastDoneDate", lastDoneDate?.toString())
    put("isFinished", isFinished)
    put("isDismissed", isDismissed)
    put("isReminding", isReminding)
    put("isKept", isKept)
    put("uid", uid)
}

private fun JsonObject.toReminderEntity(): ReminderEntity {
    val converters = Converters()
    return ReminderEntity(
        id = required("id") { it.longOrNull },
        plantingId = required("plantingId") { it.longOrNull },
        type = requireNotNull(converters.textToReminderType(text("type"))) { "No type" },
        title = text("title"),
        savedReminderId = value("savedReminderId")?.longOrNull,
        dueDate = date("dueDate"),
        isFixedDate = flag("isFixedDate"),
        everyDays = value("everyDays")?.intOrNull,
        untilDate = date("untilDate"),
        startingDays = value("startingDays")?.intOrNull,
        source = requireNotNull(converters.textToReminderSource(text("source"))) { "No source" },
        daysBefore = required("daysBefore") { it.intOrNull },
        firstDoneDate = date("firstDoneDate"),
        lastDoneDate = date("lastDoneDate"),
        isFinished = flag("isFinished"),
        isDismissed = flag("isDismissed"),
        isReminding = flag("isReminding"),
        isKept = flag("isKept"),
        // Text saved before rows had one is filled in by UndoRepository.
        uid = text("uid").orEmpty(),
    )
}

private fun kotlinx.serialization.json.JsonObjectBuilder.putState(state: PlantingState) {
    put("plantedDate", state.plantedDate.toString())
    put("isPlanned", state.isPlanned)
    put("harvestStartedDate", state.harvestStartedDate?.toString())
    put("removedDate", state.removedDate?.toString())
    put("isCanceled", state.isCanceled)
    put("clearedBedName", state.clearedBedName)
    put("suggestedZone", state.suggestedZone)
}

private fun JsonObject.state(key: String): PlantingState {
    val state = getValue(key).jsonObject
    return PlantingState(
        plantedDate = requireNotNull(state.date("plantedDate")) { "No planted date" },
        isPlanned = state.flag("isPlanned"),
        harvestStartedDate = state.date("harvestStartedDate"),
        removedDate = state.date("removedDate"),
        isCanceled = state.flag("isCanceled"),
        clearedBedName = state.text("clearedBedName"),
        suggestedZone = state.text("suggestedZone"),
    )
}

private fun JsonObject.objects(key: String): List<JsonObject> = getValue(key).jsonArray.map { it.jsonObject }

private fun JsonObject.value(key: String): JsonPrimitive? = get(key)?.jsonPrimitive

private fun <T : Any> JsonObject.required(key: String, read: (JsonPrimitive) -> T?): T =
    requireNotNull(value(key)?.let(read)) { "No $key" }

private fun JsonObject.text(key: String): String? = value(key)?.contentOrNull

private fun JsonObject.date(key: String): LocalDate? = text(key)?.let(LocalDate::parse)

private fun JsonObject.flag(key: String): Boolean = required(key) { it.booleanOrNull }
