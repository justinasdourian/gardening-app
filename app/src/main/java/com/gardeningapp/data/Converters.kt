package com.gardeningapp.data

import androidx.room.TypeConverter
import java.time.LocalDate

/**
 * Stores calendar dates as ISO-8601 text ("2026-04-15"). Text keeps the database readable
 * when debugging and sorts correctly; no time or zone is stored, so dates never shift.
 */
class Converters {
    @TypeConverter
    fun localDateToText(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun textToLocalDate(text: String?): LocalDate? = text?.let(LocalDate::parse)
}
