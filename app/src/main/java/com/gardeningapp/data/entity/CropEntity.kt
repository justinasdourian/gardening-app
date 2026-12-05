package com.gardeningapp.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A crop in the user's catalog, e.g. "Tomato". The catalog grows as the user types new names.
 *
 * [name] is the display form (cleaned, first-entered casing). [normalizedName] is the
 * case-folded key that makes "Tomato" and " tomato" the same crop; it is unique.
 * Future per-crop facts (days to harvest, plant family for rotation) attach to this table.
 */
@Entity(
    tableName = "crops",
    indices = [Index(value = ["normalizedName"], unique = true)],
)
data class CropEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedName: String,
)
