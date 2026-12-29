package com.gardeningapp.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A custom reminder in her own list. */
@Entity(tableName = "saved_reminders")
data class SavedReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val days: Int,
    val everyDays: Int?,
)
