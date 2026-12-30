package com.gardeningapp.data

import kotlinx.datetime.LocalDate

/**
 * An active bed as the app sees it. Its plantings' areas are measured inside it, from its top-left corner before
 * turning, so they keep those numbers wherever the bed sits or however it is turned.
 */
data class Bed(
    val id: Long,
    val name: String,
    val rowCount: Int,
    val columnCount: Int,
    val placement: BedPlacement,
    val gardenId: Long = 0,
) {
    /** The yard cells the bed covers, which depends on its rotation. */
    val footprint: YardRect get() = YardGeometry.footprint(rowCount, columnCount, placement)
}

/** A crop in an area of a bed, active or historical. */
data class Planting(
    val id: Long,
    val bedId: Long,
    val area: BedArea,
    /** Never changes for a crop. */
    val cropId: Long,
    val cropName: String,
    val variety: String?,
    val sowing: Sowing,
    /** Null when [sowing] is [Sowing.Sown], else at least 1. */
    val plantCount: Int?,
    val plantedDate: LocalDate,
    /** Null while the crop is in the ground. */
    val removedDate: LocalDate?,
    /** The gardener's notes, at most [GardenRepository.MAX_NOTES_LENGTH] characters, or null when there are none. */
    val notes: String?,
    /** A planned planting that was canceled before it went in. Always false for an active planting. */
    val isCanceled: Boolean,
    /** The packet this was planted from, or null. Its crop is always [cropId]. */
    val seedPacketId: Long?,
    /** Not marked planted yet, whatever its date. Stays true on a canceled plan. */
    val isPlanned: Boolean = false,
    /** The day harvesting began: the earlier of [ownHarvestStartDate] and her first logged harvest, or null. */
    val harvestStartedDate: LocalDate? = null,
    /** The day she tapped Start harvest, on or after [plantedDate], or null. Always null while planned. */
    val ownHarvestStartDate: LocalDate? = null,
    /** The day of her first logged harvest, or null when she has logged none. */
    val firstHarvestDate: LocalDate? = null,
    /** False when she turned phone notifications off for this planting. */
    val isNotifying: Boolean = true,
    /** The zone its timing suggestion was for, such as "7b", or null when it has no suggestion. */
    val suggestedZone: String? = null,
) {
    val isActive: Boolean get() = removedDate == null
}

/**
 * How long something took the last time she grew the same crop, in days after planting. [harvestDays] is how long she
 * picked for, at least 1, and null for anything but Harvest, or while that planting is still growing.
 */
data class LastTime(val days: Int, val harvestDays: Int? = null)

/**
 * One planting as History lists it, with the bed's name as it was when the crop was cleared (current while growing) and
 * the garden it is in. [isGardenRemoved] marks a garden she removed, whose plantings History keeps.
 */
data class HistoryEntry(
    val planting: Planting,
    val bedName: String,
    val gardenId: Long = 0,
    val gardenName: String = "",
    val isGardenRemoved: Boolean = false,
)

/** Thrown when an area would overlap the active plantings [plantingIds] in its bed. */
class AreaOverlapException(val plantingIds: List<Long>) :
    IllegalStateException("Area overlaps plantings $plantingIds")

/** One map of beds. [zone], such as "7b", is null until she enters a ZIP code or picks one. */
data class Garden(val id: Long, val name: String, val zipCode: String?, val zone: String?)

/** A bed move, as [GardenList.undoMove] takes it back: the bed as it was. */
data class BedMove(
    val bedId: Long,
    val fromGardenId: Long,
    val toGardenId: Long,
    val oldName: String,
    /** The name the move left it with: [oldName], or a "Bed N" one when that was taken. */
    val newName: String,
    val oldPlacement: BedPlacement,
)

/** Thrown when adding a garden while she has [limit]. */
class GardenLimitException(val limit: Int) : IllegalStateException("At most $limit gardens can be added")

/** Thrown when another of her gardens is already named [name], ignoring case. */
class GardenNameTakenException(val name: String) : IllegalStateException("Another garden is already named $name")

/** Thrown when removing her only garden. */
class LastGardenException : IllegalStateException("Her only garden can't be removed")

/** Thrown when adding a bed to a yard that already has [limit] active beds. */
class BedLimitException(val limit: Int) : IllegalStateException("A yard holds at most $limit beds")

/** Thrown when an active bed already has [name], ignoring case. Archived beds keep their names free. */
class BedNameTakenException(val name: String) : IllegalStateException("Another bed is already named $name")

/** Thrown when a bed would sit on top of another active bed. Beds that share an edge don't overlap. */
class BedOverlapException : IllegalStateException("Bed would overlap another bed")

/** Thrown when removing a bed that still has the active or planned plantings [plantingIds]. */
class BedNotEmptyException(val plantingIds: List<Long>) :
    IllegalStateException("Bed still has ${plantingIds.size} plantings")

/** What removing a bed did to it. */
enum class BedRemoval {
    /** The bed never had a planting, so its row is gone. */
    Deleted,

    /** The bed has planting history, so it left the map but stays in the database. */
    Archived,
}

/** How much of a packet is left. [stored] is the name kept in the database, so reordering this enum is safe. */
enum class SeedAmount(val stored: String) {
    Full("FULL"),
    Some("SOME"),
    Low("LOW"),
    Empty("EMPTY"),
}

/** A packet of seed. [year] is the year it was packed for or saved; [seedCount] is the count when it was full. */
data class SeedPacket(
    val id: Long,
    val cropId: Long,
    val cropName: String,
    val variety: String?,
    val year: Int?,
    val amount: SeedAmount,
    val seedCount: Int?,
    val source: String?,
    /** At most [GardenRepository.MAX_NOTES_LENGTH] characters, or null when there are none. */
    val notes: String?,
    val growing: GrowingInfo = GrowingInfo(),
) {
    val isUsedUp: Boolean get() = amount == SeedAmount.Empty
}

/** What the gardener enters for a packet. [cropName] may be new; the repository cleans every field. */
data class PacketDraft(
    val cropName: String,
    val variety: String?,
    val year: Int?,
    val amount: SeedAmount,
    val seedCount: Int?,
    val source: String?,
    val notes: String?,
    val growing: GrowingInfo = GrowingInfo(),
)

/** A packet and the plantings that came from it, newest planted first. */
data class PacketDetails(val packet: SeedPacket, val plantedFrom: List<HistoryEntry>)

/** Thrown when changing the crop of a packet that plantings are linked to. */
class PacketCropLockedException(val packetId: Long) :
    IllegalStateException("Packet $packetId has plantings, so its crop can't change")

/** Thrown when deleting a packet that something in the ground was planted from. */
class PacketPlantedFromException(val packetId: Long) :
    IllegalStateException("Packet $packetId was planted from, so it can't be deleted")

/** A crop name offered while typing, with how many of its packets aren't used up. */
data class CropSuggestion(val name: String, val packetsOnHand: Int)

/** Thrown when renaming a crop to the name of a different crop. A case-only change is allowed. */
class CropNameTakenException(val name: String) : IllegalStateException("Another crop is already named $name")

/** Thrown when renaming a variety to a different variety the crop already has. A case-only change is allowed. */
class VarietyNameTakenException(val name: String) : IllegalStateException("The crop already has a variety named $name")

/** How many other packets and plantings use a variety, for asking whether a rename should reach them. */
data class VarietyUsage(val packets: Int, val plantings: Int) {
    val isUnused: Boolean get() = packets == 0 && plantings == 0
}

/** One named variety of a crop, with what uses it. Counts include used-up packets and cleared or canceled plantings. */
data class CropVariety(
    val name: String,
    val packets: Int,
    val plantings: Int,
    /** The variety's newest packet (newest year first, no year last), or null when it has none. */
    val newestPacketId: Long?,
    /** The variety's newest planting History can show (not canceled), or null when there is none. */
    val newestPlantingId: Long?,
)

/** A crop with its named varieties, for the crop sheet. [plantings] counts every planting, whatever its variety. */
data class CropDetails(
    val id: Long,
    val name: String,
    val packets: Int,
    val plantings: Int,
    val varieties: List<CropVariety>,
)
