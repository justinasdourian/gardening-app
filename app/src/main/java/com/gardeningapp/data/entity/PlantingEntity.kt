package com.gardeningapp.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One crop planted in one square of a bed, from [plantedDate] until [removedDate].
 * Rows are never deleted: clearing a square sets [removedDate], so this table is also the history.
 *
 * [activeMarker] is `true` while the planting is in the ground and `null` once removed. It exists
 * only so a unique index can allow one active planting per square; see docs/decisions/data.md.
 *
 * [notes] is the gardener's free text, null when empty. [isCanceled] marks a planned planting cleared before it
 * went in the ground. [clearedBedName] is the bed's name when the planting was cleared. The last two are only
 * ever set on a cleared row. [seedPacketId] is the packet it came from, if the gardener said; its crop is always
 * this planting's crop.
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
        ForeignKey(
            entity = SeedPacketEntity::class,
            parentColumns = ["id"],
            childColumns = ["seedPacketId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["bedId", "rowIndex", "columnIndex", "activeMarker"], unique = true),
        Index(value = ["cropId"]),
        Index(value = ["seedPacketId"]),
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
    val notes: String? = null,
    @ColumnInfo(defaultValue = "0") val isCanceled: Boolean = false,
    val clearedBedName: String? = null,
    val seedPacketId: Long? = null,
) {
    init {
        require(activeMarker == activeMarkerFor(removedDate)) {
            "activeMarker must be true when removedDate is null and null otherwise"
        }
        require(removedDate != null || (!isCanceled && clearedBedName == null)) {
            "isCanceled and clearedBedName are only valid on a cleared planting"
        }
    }

    /** Copy with a new removal date, keeping [activeMarker] consistent. */
    fun withRemovedDate(date: LocalDate?): PlantingEntity =
        copy(removedDate = date, activeMarker = activeMarkerFor(date))

    companion object {
        fun activeMarkerFor(removedDate: LocalDate?): Boolean? = if (removedDate == null) true else null
    }
}
