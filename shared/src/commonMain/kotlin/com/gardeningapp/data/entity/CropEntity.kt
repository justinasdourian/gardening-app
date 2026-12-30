package com.gardeningapp.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.newUid

/**
 * A crop in the user's catalog, such as "Tomato". The catalog grows as the user types new names.
 *
 * [name] is the display form, as first entered. [normalizedName] is the unique matching key
 * from [com.gardeningapp.data.CropNames.key]. [sowing] is the method last saved for the crop, null if none yet.
 */
@Entity(
    tableName = "crops",
    indices = [Index(value = ["normalizedName"], unique = true), Index(value = ["uid"], unique = true)],
)
data class CropEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val normalizedName: String,
    val sowing: Sowing? = null,
    @ColumnInfo(defaultValue = "") val uid: String = newUid(),
)
