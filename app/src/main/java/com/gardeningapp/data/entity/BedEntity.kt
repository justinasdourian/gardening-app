package com.gardeningapp.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A raised bed laid out as a grid of one-foot squares.
 *
 * [widthSquares] is the number of columns and [lengthSquares] the number of rows.
 * V1 creates a single 4x8 bed; the table exists so multiple beds need no migration.
 */
@Entity(tableName = "beds")
data class BedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val widthSquares: Int,
    val lengthSquares: Int,
)
