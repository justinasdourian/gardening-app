package com.gardeningapp.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gardeningapp.data.BedArea
import com.gardeningapp.data.Sowing
import com.gardeningapp.data.newUid
import kotlinx.datetime.LocalDate

/**
 * One crop in one area of a bed, from [plantedDate] until [removedDate]. Rows are never deleted: clearing a planting
 * sets [removedDate], so this table is also the history. A cleared planting keeps its last area.
 *
 * The area is [areaLeft], [areaTop], [areaWidth] and [areaHeight], in whole eighths of an inch inside the bed (see
 * [BedArea]). [sowing] says how it went in: [plantCount] is null for [Sowing.Sown] and at least 1 for
 * [Sowing.Planted]. Overlap between active plantings is the repository's rule, not an index's.
 *
 * [isPlanned] is true until she marks a plan planted, whatever [plantedDate] says. [harvestStartedDate] is the day
 * she tapped Start harvest (logged harvests can start it earlier, see [HarvestEntity]), and [isNotifying] is false when
 * she turned this planting's notifications off. [suggestedZone] is the zone (such as "7b") its timing suggestion was
 * for, or null when it has none.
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
        Index(value = ["bedId"]),
        Index(value = ["cropId"]),
        Index(value = ["seedPacketId"]),
        Index(value = ["uid"], unique = true),
    ],
)
data class PlantingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bedId: Long,
    val areaLeft: Int,
    val areaTop: Int,
    val areaWidth: Int,
    val areaHeight: Int,
    val cropId: Long,
    val variety: String?,
    val sowing: Sowing,
    val plantCount: Int?,
    val plantedDate: LocalDate,
    val removedDate: LocalDate?,
    val notes: String? = null,
    @ColumnInfo(defaultValue = "0") val isCanceled: Boolean = false,
    val clearedBedName: String? = null,
    val seedPacketId: Long? = null,
    @ColumnInfo(defaultValue = "0") val isPlanned: Boolean = false,
    val harvestStartedDate: LocalDate? = null,
    @ColumnInfo(defaultValue = "1") val isNotifying: Boolean = true,
    val suggestedZone: String? = null,
    @ColumnInfo(defaultValue = "") val uid: String = newUid(),
) {
    init {
        require(
            when (sowing) {
                Sowing.Sown -> plantCount == null
                Sowing.Planted -> plantCount != null && plantCount >= 1
            },
        ) { "A sown planting has no plant count, and a planted one has at least 1" }
        require(removedDate != null || (!isCanceled && clearedBedName == null)) {
            "isCanceled and clearedBedName are only valid on a cleared planting"
        }
        require(harvestStartedDate == null || (!isPlanned && harvestStartedDate >= plantedDate)) {
            "Harvest starts on or after the planted date, and not while planned"
        }
    }

    /** The planting's rectangle in its bed. */
    val area: BedArea get() = BedArea(areaLeft, areaTop, areaWidth, areaHeight)
}
