package com.gardeningapp.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gardeningapp.data.newUid
import kotlinx.datetime.LocalDate

/**
 * One map of beds. [zipCode] and [zone] are null until she enters them. A removed garden with history keeps its row,
 * with [removedDate] set, so History can still name it.
 */
@Entity(tableName = "gardens", indices = [Index(value = ["uid"], unique = true)])
data class GardenEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val zipCode: String?,
    val zone: String?,
    val createdDate: LocalDate,
    val removedDate: LocalDate? = null,
    @ColumnInfo(defaultValue = "") val uid: String = newUid(),
)
