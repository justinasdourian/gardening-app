package com.gardeningapp.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gardeningapp.data.YardGeometry
import com.gardeningapp.data.newUid
import kotlinx.datetime.LocalDate

/**
 * A raised bed laid out as a grid of one-foot squares. [yardX] and [yardY] are the top-left corner of its
 * footprint on its garden's map, [quarterTurns] is its clockwise rotation, and [archivedDate] is null while the
 * bed is on the map.
 */
@Entity(
    tableName = "beds",
    foreignKeys = [
        ForeignKey(
            entity = GardenEntity::class,
            parentColumns = ["id"],
            childColumns = ["gardenId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["gardenId"]), Index(value = ["uid"], unique = true)],
)
data class BedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val rowCount: Int,
    val columnCount: Int,
    val yardX: Int,
    val yardY: Int,
    val quarterTurns: Int,
    val archivedDate: LocalDate? = null,
    val gardenId: Long,
    @ColumnInfo(defaultValue = "") val uid: String = newUid(),
) {
    init {
        require(rowCount in SIZE_RANGE) { "rowCount must be in $SIZE_RANGE, was $rowCount" }
        require(columnCount in SIZE_RANGE) { "columnCount must be in $SIZE_RANGE, was $columnCount" }
        require(quarterTurns in 0..3) { "quarterTurns must be 0 to 3, was $quarterTurns" }
        require(yardX in COORDINATE_RANGE && yardY in COORDINATE_RANGE) {
            "yard position must be within ${YardGeometry.MAX_COORDINATE} ft, was ($yardX, $yardY)"
        }
    }

    companion object {
        /** Feet per side. */
        val SIZE_RANGE = 1..10
        private val COORDINATE_RANGE = -YardGeometry.MAX_COORDINATE..YardGeometry.MAX_COORDINATE
    }
}
