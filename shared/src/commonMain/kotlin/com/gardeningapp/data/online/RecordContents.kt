package com.gardeningapp.data.online

import com.gardeningapp.data.ReminderSource
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.Sowing
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/*
 * What each kind of record holds. These names are the saved format, which every version has to read: a new field or
 * kind raises RecordFormat.VERSION. A field with a default is left out while it holds it, so that adding one doesn't
 * make every phone save its whole garden again. See docs/decisions/accounts.md.
 */

internal sealed interface RecordContents

@Serializable
internal data class GardenContents(
    val name: String,
    val zipCode: String? = null,
    val zone: String? = null,
    val createdDate: LocalDate? = null,
    val removedDate: LocalDate? = null,
) : RecordContents

/** A bed's size before turning, the middle of it in the yard and its turn, in eighths of an inch and degrees. */
@Serializable
internal data class BedContents(
    val name: String,
    val shape: String,
    val width: Int,
    val length: Int,
    val centerX: Int,
    val centerY: Int,
    val angle: Int,
    val archivedDate: LocalDate? = null,
) : RecordContents

@Serializable
internal data class PlantingContents(
    val bedId: String,
    val cropName: String,
    val variety: String? = null,
    val areaLeft: Int,
    val areaTop: Int,
    val areaWidth: Int,
    val areaHeight: Int,
    val sowing: Sowing,
    val plantCount: Int? = null,
    val plantedDate: LocalDate,
    val removedDate: LocalDate? = null,
    val notes: String? = null,
    val isCanceled: Boolean = false,
    val clearedBedName: String? = null,
    val packetId: String? = null,
    val isPlanned: Boolean = false,
    val harvestStartedDate: LocalDate? = null,
    val suggestedZone: String? = null,
) : RecordContents

/** Without "Remind me" and the notice days, which are hers and not the garden's: see [ReminderAlertContents]. */
@Serializable
internal data class ReminderContents(
    val plantingId: String,
    val type: ReminderType,
    val title: String? = null,
    val savedReminderId: String? = null,
    val dueDate: LocalDate? = null,
    val isFixedDate: Boolean = false,
    val everyDays: Int? = null,
    val untilDate: LocalDate? = null,
    val startingDays: Int? = null,
    val source: ReminderSource,
    val firstDoneDate: LocalDate? = null,
    val lastDoneDate: LocalDate? = null,
    val isFinished: Boolean = false,
    val isDismissed: Boolean = false,
    val isKept: Boolean = false,
) : RecordContents

@Serializable
internal data class HarvestContents(val plantingId: String, val date: LocalDate, val details: String? = null) :
    RecordContents

/** A crop's remembered sowing is with her settings: see [SowingContents]. */
@Serializable
internal data class CropContents(val name: String) : RecordContents

@Serializable
internal data class PacketContents(
    val cropId: String,
    val variety: String? = null,
    val year: Int? = null,
    val amount: SeedAmount,
    val seedCount: Int? = null,
    val source: String? = null,
    val notes: String? = null,
    val daysToMaturityMin: Int? = null,
    val daysToMaturityMax: Int? = null,
    val daysToEmergeMin: Int? = null,
    val daysToEmergeMax: Int? = null,
    val plantingDepth: String? = null,
    val spacing: String? = null,
) : RecordContents

/** Her app settings. A null [harvestSeed] means none has been picked. */
@Serializable
internal data class SettingsContents(
    val isNotificationsOn: Boolean = true,
    val isSuggestionsOn: Boolean = true,
    val isHarvestBasketOn: Boolean = true,
    val harvestSeed: Long? = null,
) : RecordContents

/** Her usual timing for one type, which is its ID. */
@Serializable
internal data class UsualContents(val isOn: Boolean, val days: Int, val everyDays: Int? = null) : RecordContents

@Serializable
internal data class SavedReminderContents(val title: String, val days: Int, val everyDays: Int? = null) :
    RecordContents

/** A planting's notification switch, saved only once she turns it off. Its ID is the planting's. */
@Serializable
internal data class PlantingAlertContents(val isNotifying: Boolean = true) : RecordContents

/** "Remind me" and the notice days of a reminder, saved only when they aren't the default. Its ID is the reminder's. */
@Serializable
internal data class ReminderAlertContents(val isReminding: Boolean = true, val daysBefore: Int = 0) : RecordContents

/** How she last sowed a crop. Its ID is the crop's. */
@Serializable
internal data class SowingContents(val cropName: String, val sowing: Sowing) : RecordContents
