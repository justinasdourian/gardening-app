package com.gardeningapp.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One crop planted in one square of a bed, from [plantedDate] until [removedDate].
 *
 * Clearing a square sets [removedDate]; rows are never deleted, so this table is also the
 * planting history that harvest, yield and rotation features will read.
 *
 * [activeMarker] exists only to let SQLite enforce "one active planting per square":
 * it is `true` while the planting is in the ground and `null` once removed. The unique
 * index on (bedId, rowIndex, columnIndex, activeMarker) then allows any number of removed
 * plantings per square (SQLite treats NULLs as distinct) but only one active one.
 * The value is derived from [removedDate] and checked in `init`, so it can't drift.
 * See docs/decisions.md for why this beats a partial index under Room.
 */
@Entity(
    tableName = "plantings",
    foreignKeys = [
        ForeignKey(
            entity = BedEntity::class,
            parentColumns = ["id"],
            childColumns = ["bedId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = CropEntity::class,
            parentColumns = ["id"],
            childColumns = ["cropId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["bedId", "rowIndex", "columnIndex", "activeMarker"], unique = true),
        Index(value = ["cropId"]),
    ],
)
data class PlantingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bedId: Long,
    val rowIndex: Int,
    val columnIndex: Int,
    val cropId: Long,
    val variety: String?,
    val plantCount: Int,
    val plantedDate: LocalDate,
    val removedDate: LocalDate?,
    val activeMarker: Boolean? = activeMarkerFor(removedDate),
) {
    init {
        require(activeMarker == activeMarkerFor(removedDate)) {
            "activeMarker must be true when removedDate is null and null otherwise"
        }
    }

    /** Copy with a new removal date, keeping [activeMarker] consistent. */
    fun withRemovedDate(date: LocalDate?): PlantingEntity =
        copy(removedDate = date, activeMarker = activeMarkerFor(date))

    companion object {
        fun activeMarkerFor(removedDate: LocalDate?): Boolean? =
            if (removedDate == null) true else null
    }
}
