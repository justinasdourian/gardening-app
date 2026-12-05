package com.gardeningapp.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A crop in the user's catalog, such as "Tomato". The catalog grows as the user types new names.
 *
 * [name] is the display form, as first entered. [normalizedName] is the unique matching key
 * from [com.gardeningapp.data.CropNames.key].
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
