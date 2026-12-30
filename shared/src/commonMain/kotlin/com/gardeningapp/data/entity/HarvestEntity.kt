package com.gardeningapp.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gardeningapp.data.newHarvestUid
import kotlinx.datetime.LocalDate

/** One logged picking of a planting: the day she picked and, if she wrote any, her [details]. */
@Entity(
    tableName = "harvests",
    foreignKeys = [
        ForeignKey(
            entity = PlantingEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantingId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["plantingId"]), Index(value = ["uid"], unique = true)],
)
data class HarvestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantingId: Long,
    val date: LocalDate,
    val details: String? = null,
    @ColumnInfo(defaultValue = "") val uid: String = newHarvestUid(),
)
