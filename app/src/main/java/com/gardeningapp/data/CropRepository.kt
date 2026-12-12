package com.gardeningapp.data

import com.gardeningapp.data.dao.CropDao
import com.gardeningapp.data.dao.PlantingDao
import com.gardeningapp.data.entity.CropEntity

/** The crop catalog: creating crops and suggesting names. [GardenRepository] and [SeedRepository] call it. */
class CropRepository internal constructor(private val crops: CropDao, private val plantings: PlantingDao) {
    /** Crop names used before that start with [prefix], case-insensitively. */
    suspend fun suggestCropNames(prefix: String, limit: Int = SUGGESTION_LIMIT): List<String> =
        crops.suggestNames(CropNames.escapeLike(CropNames.key(prefix)), limit)

    /** Varieties used before with [cropName] that start with [prefix]. */
    suspend fun suggestVarieties(cropName: String, prefix: String, limit: Int = SUGGESTION_LIMIT): List<String> {
        val crop = crops.findByNormalizedName(CropNames.key(cropName)) ?: return emptyList()
        val escapedPrefix = CropNames.escapeLike(CropNames.clean(prefix))
        return plantings.suggestVarieties(crop.id, escapedPrefix, limit)
    }

    /** The crop named [rawName], created as first spelled if it's new. Call inside the caller's transaction. */
    internal suspend fun getOrCreate(rawName: String): CropEntity {
        val name = CropNames.clean(rawName)
        require(name.isNotEmpty()) { "Crop name can't be blank" }
        val key = CropNames.key(name)
        crops.findByNormalizedName(key)?.let { return it }
        val crop = CropEntity(name = name, normalizedName = key)
        return crop.copy(id = crops.insert(crop))
    }

    companion object {
        const val SUGGESTION_LIMIT = 10
    }
}
