package com.gardeningapp.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gardeningapp.data.SeedAmount
import com.gardeningapp.data.newUid
import kotlinx.datetime.LocalDate

/**
 * One packet of seed in the user's inventory. [variety] is copied text, cleaned like a planting's. [amountPromptedOn]
 * is the last day the app asked how much is left, so it asks once per packet per day, even across a restart.
 * Field limits need a clock or product rules, so the repository checks them; see docs/decisions/data.md.
 */
@Entity(
    tableName = "seed_packets",
    foreignKeys = [
        ForeignKey(
            entity = CropEntity::class,
            parentColumns = ["id"],
            childColumns = ["cropId"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index(value = ["cropId"]), Index(value = ["uid"], unique = true)],
)
data class SeedPacketEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cropId: Long,
    val variety: String?,
    val year: Int?,
    val amount: SeedAmount,
    val seedCount: Int?,
    val source: String?,
    val notes: String?,
    val amountPromptedOn: LocalDate? = null,
    val daysToMaturityMin: Int? = null,
    val daysToMaturityMax: Int? = null,
    val daysToEmergeMin: Int? = null,
    val daysToEmergeMax: Int? = null,
    val plantingDepth: String? = null,
    val spacing: String? = null,
    @ColumnInfo(defaultValue = "") val uid: String = newUid(),
)
