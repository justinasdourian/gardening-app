package com.gardeningapp.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A raised bed laid out as a grid of one-foot squares. */
@Entity(tableName = "beds")
data class BedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val rowCount: Int,
    val columnCount: Int,
)
