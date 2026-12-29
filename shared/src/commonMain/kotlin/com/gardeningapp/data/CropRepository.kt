package com.gardeningapp.data

import com.gardeningapp.data.entity.CropEntity
import com.gardeningapp.data.entity.PlantingEntity
import com.gardeningapp.data.entity.SeedPacketEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The crop catalog: creating crops, type-ahead, and renaming crops and varieties. [GardenRepository] and
 * [SeedRepository] call it, so crop and variety rules live once.
 *
 * Names are compared by [CropNames.key], so case and extra spaces never make two names different.
 */
class CropRepository internal constructor(private val db: GardenDatabase) {
    private val crops = db.cropDao()
    private val suggestions = db.timingSuggestionDao()
    private val plantings = db.plantingDao()
    private val packets = db.seedPacketDao()

    /** The varieties the gardener has on a planting or a packet, listed under each crop's [CropNames.key]. */
    suspend fun varietiesByCrop(): Map<String, List<String>> = (plantings.getVarieties() + packets.getVarieties())
        .groupBy({ CropNames.key(it.cropName) }, { it.variety })
        .mapValues { (_, varieties) -> varieties.distinctBy(CropNames::key) }

    /** Every crop used by a planting or a packet, by name, with its packets on hand. */
    suspend fun allCrops(): List<CropSuggestion> = crops.allInUse().map { CropSuggestion(it.name, it.packetsOnHand) }

    /** Varieties of [cropName] used by a planting or a packet that start with [prefix], one per spelling. */
    suspend fun suggestVarieties(cropName: String, prefix: String, limit: Int = SUGGESTION_LIMIT): List<String> {
        val crop = crops.findByNormalizedName(CropNames.key(cropName)) ?: return emptyList()
        val prefixKey = CropNames.key(prefix)
        return varietiesOf(crop.id)
            .filter { CropNames.key(it).startsWith(prefixKey) }
            .distinctBy(CropNames::key)
            .sortedBy(CropNames::key)
            .take(limit)
    }

    /** The method last saved for the crop named [cropName], or null for a new crop or one never saved with one. */
    suspend fun rememberedSowing(cropName: String): Sowing? =
        crops.findByNormalizedName(CropNames.key(cropName))?.sowing

    /** Names of crops in use, updated live, so a rename form can tell which names are taken. */
    fun observeCropNames(): Flow<List<String>> = crops.observeNames()

    /** The crop with its varieties and what uses them, updated live. Null if there is no such crop. */
    fun observeCropDetails(cropId: Long): Flow<CropDetails?> =
        combine(crops.observeById(cropId), packets.observeForCrop(cropId), plantings.observeForCrop(cropId)) {
                crop,
                cropPackets,
                cropPlantings,
            ->
            crop?.let { cropDetails(it, cropPackets, cropPlantings) }
        }

    /** Renames a crop; seeds, plantings and History show the new name. A case-only change is allowed. */
    suspend fun renameCrop(cropId: Long, name: String) = db.transaction {
        val crop = requireNotNull(crops.getById(cropId)) { "No crop with id $cropId" }
        val cleanName = CropNames.clean(name)
        require(cleanName.isNotEmpty()) { "Crop name can't be blank" }
        val key = CropNames.key(cleanName)
        val sameName = crops.findByNormalizedName(key)?.takeIf { it.id != cropId }
        if (sameName != null) {
            // An orphan (nothing uses it) only lingers from an earlier rename or typo, so it can't block the name.
            if (crops.isUsed(sameName.id)) throw CropNameTakenException(cleanName)
            crops.delete(sameName.id)
        }
        crops.update(crop.copy(name = cleanName, normalizedName = key))
        // Saved answers go by name, so they follow it.
        if (key != crop.normalizedName) suggestions.copyCrop(crop.normalizedName, key)
    }

    /**
     * Renames a variety of one crop across every planting (cleared and canceled too) and packet of that crop.
     * A case-only change is allowed.
     *
     * @throws VarietyNameTakenException when [to] is another variety the crop already has.
     */
    suspend fun renameVariety(cropId: Long, from: String, to: String) = db.transaction {
        val target = requireNotNull(CropNames.cleanVariety(to)) { "Variety can't be blank" }
        val fromKey = CropNames.key(from)
        val toKey = CropNames.key(target)
        val plantingRows = plantings.getWithVariety(cropId)
        val packetRows = packets.getWithVariety(cropId)
        val taken = toKey != fromKey &&
            (
                plantingRows.any { CropNames.key(checkNotNull(it.variety)) == toKey } ||
                    packetRows.any { CropNames.key(checkNotNull(it.variety)) == toKey }
                )
        if (taken) throw VarietyNameTakenException(target)
        plantingRows.filter { CropNames.key(checkNotNull(it.variety)) == fromKey }
            .forEach { plantings.update(it.copy(variety = target)) }
        packetRows.filter { CropNames.key(checkNotNull(it.variety)) == fromKey }
            .forEach { packets.update(it.copy(variety = target)) }
        if (toKey != fromKey) {
            val crop = requireNotNull(crops.getById(cropId)) { "No crop with id $cropId" }
            suggestions.copyVariety(crop.normalizedName, fromKey, toKey)
        }
    }

    /** Saves [sowing] as the crop's remembered method. Call inside the caller's transaction. */
    internal suspend fun rememberSowing(cropId: Long, sowing: Sowing) = crops.setSowing(cropId, sowing)

    /** The crop named [rawName], created as first spelled if it's new. Call inside the caller's transaction. */
    internal suspend fun getOrCreate(rawName: String): CropEntity {
        val name = CropNames.clean(rawName)
        require(name.isNotEmpty()) { "Crop name can't be blank" }
        val key = CropNames.key(name)
        crops.findByNormalizedName(key)?.let { return it }
        val crop = CropEntity(name = name, normalizedName = key)
        return crop.copy(id = crops.insert(crop))
    }

    /**
     * [raw] cleaned, spelled as the crop's first planting or packet of that variety spelled it, so "sungold" saves
     * as "Sungold". Null when blank. The row being saved ([exceptPlantingId] or [exceptPacketId]) is left out, so
     * a case-only fix to the only row with a variety sticks.
     */
    internal suspend fun canonicalVariety(
        cropId: Long,
        raw: String?,
        exceptPlantingId: Long? = null,
        exceptPacketId: Long? = null,
    ): String? {
        val variety = CropNames.cleanVariety(raw) ?: return null
        val key = CropNames.key(variety)
        return varietiesOf(cropId, exceptPlantingId, exceptPacketId).firstOrNull { CropNames.key(it) == key }
            ?: variety
    }

    /** Plantings' varieties first, then packets', each oldest first. */
    private suspend fun varietiesOf(
        cropId: Long,
        exceptPlantingId: Long? = null,
        exceptPacketId: Long? = null,
    ): List<String> = plantings.getWithVariety(cropId).filter { it.id != exceptPlantingId }.mapNotNull { it.variety } +
        packets.getWithVariety(cropId).filter { it.id != exceptPacketId }.mapNotNull { it.variety }

    private fun cropDetails(
        crop: CropEntity,
        cropPackets: List<SeedPacketEntity>,
        cropPlantings: List<PlantingEntity>,
    ): CropDetails {
        val packetsByKey = cropPackets.filter { it.variety != null }.groupBy { CropNames.key(checkNotNull(it.variety)) }
        val plantingsByKey = cropPlantings.filter { it.variety != null }
            .groupBy { CropNames.key(checkNotNull(it.variety)) }
        val varieties = (packetsByKey.keys + plantingsByKey.keys).sorted().map { key ->
            val keyPackets = packetsByKey[key].orEmpty()
            val keyPlantings = plantingsByKey[key].orEmpty()
            CropVariety(
                // Saving spells a variety as first spelled, so any row's spelling will do.
                name = checkNotNull(keyPackets.firstOrNull()?.variety ?: keyPlantings.firstOrNull()?.variety),
                packets = keyPackets.size,
                plantings = keyPlantings.size,
                newestPacketId = keyPackets.minWithOrNull(newestPacketFirst)?.id,
                newestPlantingId = keyPlantings.filterNot { it.isCanceled }
                    .maxWithOrNull(compareBy({ it.plantedDate }, { it.id }))?.id,
            )
        }
        return CropDetails(crop.id, crop.name, cropPackets.size, cropPlantings.size, varieties)
    }

    companion object {
        const val SUGGESTION_LIMIT = 10
    }
}

/** Newest year first, no year last, then the latest added. */
private val newestPacketFirst = compareBy<SeedPacketEntity> { it.year == null }
    .thenByDescending { it.year }
    .thenByDescending { it.id }
