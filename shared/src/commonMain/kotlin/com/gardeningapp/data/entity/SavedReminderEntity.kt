package com.gardeningapp.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.gardeningapp.data.newUid

/** A custom reminder in her own list. */
@Entity(tableName = "saved_reminders", indices = [Index(value = ["uid"], unique = true)])
data class SavedReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val days: Int,
    val everyDays: Int?,
    @ColumnInfo(defaultValue = "") val uid: String = newUid(),
)
