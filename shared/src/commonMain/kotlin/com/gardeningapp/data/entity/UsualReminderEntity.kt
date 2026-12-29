package com.gardeningapp.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.gardeningapp.data.ReminderType

/** Her usual timing for one type. A missing row means the app's default, so Reset deletes rows. */
@Entity(tableName = "usual_reminders")
data class UsualReminderEntity(
    @PrimaryKey val type: ReminderType,
    val isOn: Boolean,
    val days: Int,
    val everyDays: Int?,
)
