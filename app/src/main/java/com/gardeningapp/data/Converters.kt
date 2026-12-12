package com.gardeningapp.data

import androidx.room.TypeConverter
import java.time.LocalDate

/** Stores calendar dates as ISO-8601 text, such as "2026-04-15". See docs/decisions/data.md. */
class Converters {
    @TypeConverter
    fun localDateToText(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun textToLocalDate(text: String?): LocalDate? = text?.let(LocalDate::parse)
}
