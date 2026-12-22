package com.gardeningapp.data

import androidx.room.withTransaction
import com.gardeningapp.data.dao.PacketWithCropName
import com.gardeningapp.data.entity.SeedPacketEntity
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * Seed packets and the link from a planting to its packet. Invalid input throws [IllegalArgumentException].
 * [clock] bounds a packet's year to 1900 through next year.
 */
class SeedRepository(
    private val db: GardenDatabase,
    private val cropRepository: CropRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val packets = db.seedPacketDao()
    private val reminders = PlantingReminders(db)

    /** Every packet, used-up ones included, grouped by crop name, updated live. */
    fun observePackets(): Flow<List<SeedPacket>> = packets.observeAll().map { rows -> rows.map { it.toModel() } }

    /**
     * The packets of [cropName] and [variety], matched by [CropNames.key] (a blank variety matches packets with
     * none), used-up ones included. Newest year first, with no year last. [exceptPacketId] is left out.
     */
    fun observeMatchingPackets(
        cropName: String,
        variety: String,
        exceptPacketId: Long? = null,
    ): Flow<List<SeedPacket>> {
        val cropKey = CropNames.key(cropName)
        val varietyKey = CropNames.key(variety)
        return observePackets().map { all ->
            all.filter {
                it.id != exceptPacketId &&
                    CropNames.key(it.cropName) == cropKey &&
                    CropNames.key(it.variety.orEmpty()) == varietyKey
            }.sortedWith(compareByDescending<SeedPacket> { it.year ?: Int.MIN_VALUE }.thenByDescending { it.id })
        }
    }

    /** One packet, or null once it is deleted. */
    fun observePacket(id: Long): Flow<SeedPacket?> = packets.observeWithCropName(id).map { it?.toModel() }

    /** A packet and what was planted from it, or null once the packet is deleted. */
    fun observePacketDetails(id: Long): Flow<PacketDetails?> =
        combine(packets.observeWithCropName(id), packets.observePlantedFrom(id)) { packet, planted ->
            packet?.let { PacketDetails(it.toModel(), planted.map { row -> row.toEntry() }) }
        }

    /** Adds a packet, creating its crop if it's new. Returns the packet's id. */
    suspend fun addPacket(draft: PacketDraft): Long = db.withTransaction {
        val crop = cropRepository.getOrCreate(draft.cropName)
        val variety = cropRepository.canonicalVariety(crop.id, draft.variety)
        packets.insert(draft.toEntity(id = 0, cropId = crop.id, variety = variety))
    }

    /**
     * Saves edits to a packet.
     *
     * With [renameVarietyEverywhere], the packet's old variety is renamed to the draft's across every planting and
     * packet of the crop, in the same transaction; the crop must be unchanged and both varieties set. Without it,
     * only this packet takes the new variety.
     *
     * @throws PacketCropLockedException when the crop changed and plantings are linked to the packet.
     * @throws VarietyNameTakenException when renaming everywhere onto another variety the crop has.
     */
    suspend fun updatePacket(id: Long, draft: PacketDraft, renameVarietyEverywhere: Boolean = false) =
        db.withTransaction {
            val existing = requirePacket(id)
            val crop = cropRepository.getOrCreate(draft.cropName)
            if (crop.id != existing.cropId && packets.countLinked(id) > 0) throw PacketCropLockedException(id)
            if (renameVarietyEverywhere) {
                require(crop.id == existing.cropId) { "A variety can't be renamed everywhere while the crop changes" }
                val from = requireNotNull(existing.variety) { "Packet $id has no variety to rename" }
                cropRepository.renameVariety(crop.id, from, draft.variety.orEmpty())
            }
            val variety = cropRepository.canonicalVariety(crop.id, draft.variety, exceptPacketId = id)
            packets.update(
                draft.toEntity(id = id, cropId = crop.id, variety = variety)
                    .copy(amountPromptedOn = existing.amountPromptedOn),
            )
            val days = existing.daysToMaturityMin
            if (days != draft.growing.daysToMaturity?.min) reminders.onPacketChanged(id)
        }

    /** The packets other than [exceptPacketId], and the plantings, of [cropId] that use [variety]. */
    suspend fun varietyUsage(cropId: Long, variety: String, exceptPacketId: Long): VarietyUsage {
        val key = CropNames.key(variety)
        return VarietyUsage(
            packets = packets.getWithVariety(cropId).count {
                it.id != exceptPacketId &&
                    CropNames.key(checkNotNull(it.variety)) == key
            },
            plantings = db.plantingDao().getWithVariety(cropId).count {
                CropNames.key(checkNotNull(it.variety)) == key
            },
        )
    }

    suspend fun setAmount(id: Long, amount: SeedAmount) = db.withTransaction {
        packets.update(requirePacket(id).copy(amount = amount))
    }

    /**
     * Deletes a packet. Planned and canceled plantings that point to it are unlinked first, and a harvest date that
     * came from it goes with it.
     *
     * @throws PacketPlantedFromException when anything planted from it has gone in the ground.
     */
    suspend fun deletePacket(id: Long) = db.withTransaction {
        requirePacket(id)
        if (packets.countPlantedFrom(id) > 0) throw PacketPlantedFromException(id)
        val linked = db.plantingDao().getActiveFromPacket(id)
        packets.unlinkPlantings(id)
        for (planting in linked) reminders.onUpdated(planting, planting.copy(seedPacketId = null))
        packets.delete(id)
    }

    /** [cropName]'s packets that aren't used up, newest year first. Empty for an unknown crop. */
    suspend fun packetsFor(cropName: String): List<SeedPacket> {
        val crop = db.cropDao().findByNormalizedName(CropNames.key(cropName)) ?: return emptyList()
        return packets.getUsableForCrop(crop.id).map { it.toModel() }
    }

    /**
     * Whether to ask "How much is left?" about a packet. Returns true and records [today] if it hasn't been
     * asked today; false after that, and false for a packet that no longer exists.
     */
    suspend fun claimAmountPrompt(id: Long, today: LocalDate): Boolean = db.withTransaction {
        val packet = packets.getById(id) ?: return@withTransaction false
        if (packet.amountPromptedOn == today) return@withTransaction false
        packets.update(packet.copy(amountPromptedOn = today))
        true
    }

    private suspend fun requirePacket(id: Long): SeedPacketEntity =
        requireNotNull(packets.getById(id)) { "No packet with id $id" }

    private fun PacketDraft.toEntity(id: Long, cropId: Long, variety: String?): SeedPacketEntity {
        val maxYear = LocalDate.now(clock).year + 1
        require(year == null || year in MIN_YEAR..maxYear) { "Year must be $MIN_YEAR to $maxYear" }
        require(seedCount == null || seedCount in SEED_COUNT_RANGE) { "Seed count must be in $SEED_COUNT_RANGE" }
        val cleanSource = CropNames.cleanVariety(source)
        require(cleanSource == null || cleanSource.length <= MAX_SOURCE_LENGTH) {
            "Source can't be longer than $MAX_SOURCE_LENGTH characters"
        }
        return SeedPacketEntity(
            id = id,
            cropId = cropId,
            variety = variety,
            year = year,
            amount = amount,
            seedCount = seedCount,
            source = cleanSource,
            notes = cleanNotes(notes),
            daysToMaturityMin = growing.daysToMaturity?.min,
            daysToMaturityMax = growing.daysToMaturity?.max,
            daysToEmergeMin = growing.daysToEmerge?.min,
            daysToEmergeMax = growing.daysToEmerge?.max,
            plantingDepth = cleanGrowingText(growing.plantingDepth),
            spacing = cleanGrowingText(growing.spacing),
        )
    }

    private fun cleanGrowingText(text: String?): String? {
        val clean = CropNames.cleanVariety(text)
        require(clean == null || clean.length <= MAX_GROWING_TEXT_LENGTH) {
            "Depth and spacing can't be longer than $MAX_GROWING_TEXT_LENGTH characters"
        }
        return clean
    }

    companion object {
        const val MIN_YEAR = 1900
        val SEED_COUNT_RANGE = 1..100_000
        const val MAX_SOURCE_LENGTH = 100

        /** Longest planting depth or spacing. */
        const val MAX_GROWING_TEXT_LENGTH = 40
    }
}

private fun PacketWithCropName.toModel() = SeedPacket(
    id = packet.id,
    cropId = packet.cropId,
    cropName = cropName,
    variety = packet.variety,
    year = packet.year,
    amount = packet.amount,
    seedCount = packet.seedCount,
    source = packet.source,
    notes = packet.notes,
    growing = GrowingInfo(
        daysToMaturity = dayRange(packet.daysToMaturityMin, packet.daysToMaturityMax),
        daysToEmerge = dayRange(packet.daysToEmergeMin, packet.daysToEmergeMax),
        plantingDepth = packet.plantingDepth,
        spacing = packet.spacing,
    ),
)

private fun dayRange(min: Int?, max: Int?): DayRange? = min?.let { DayRange(it, max ?: it) }
