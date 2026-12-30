package com.gardeningapp.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gardeningapp.data.ReminderSource
import com.gardeningapp.data.ReminderType
import com.gardeningapp.data.newUid
import kotlinx.datetime.LocalDate

/** One reminder of a planting. See [com.gardeningapp.data.Reminder] for what the columns mean. */
@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = PlantingEntity::class,
            parentColumns = ["id"],
            childColumns = ["plantingId"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = SavedReminderEntity::class,
            parentColumns = ["id"],
            childColumns = ["savedReminderId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(
            value = ["plantingId"],
        ), Index(value = ["savedReminderId"]), Index(value = ["uid"], unique = true),
    ],
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plantingId: Long,
    val type: ReminderType,
    val title: String?,
    val savedReminderId: Long?,
    val dueDate: LocalDate?,
    val isFixedDate: Boolean,
    val everyDays: Int?,
    val untilDate: LocalDate?,
    val startingDays: Int?,
    val source: ReminderSource,
    val daysBefore: Int,
    val firstDoneDate: LocalDate?,
    val lastDoneDate: LocalDate?,
    val isFinished: Boolean,
    val isDismissed: Boolean,
    val isReminding: Boolean,
    val isKept: Boolean,
    @ColumnInfo(defaultValue = "") val uid: String = newUid(),
)
