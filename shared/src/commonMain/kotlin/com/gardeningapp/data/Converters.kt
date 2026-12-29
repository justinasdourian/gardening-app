package com.gardeningapp.data

import androidx.room.TypeConverter
import kotlinx.datetime.LocalDate

/** Stores calendar dates as ISO-8601 text, such as "2026-04-15". See docs/decisions/data.md. */
class Converters {
    @TypeConverter
    fun localDateToText(date: LocalDate?): String? = date?.toString()

    @TypeConverter
    fun textToLocalDate(text: String?): LocalDate? = text?.let(LocalDate::parse)

    @TypeConverter
    fun seedAmountToText(amount: SeedAmount?): String? = amount?.stored

    @TypeConverter
    fun textToSeedAmount(text: String?): SeedAmount? =
        text?.let { stored -> SeedAmount.entries.first { it.stored == stored } }

    @TypeConverter
    fun sowingToText(sowing: Sowing?): String? = sowing?.stored

    @TypeConverter
    fun textToSowing(text: String?): Sowing? = text?.let { stored -> Sowing.entries.first { it.stored == stored } }

    @TypeConverter
    fun reminderTypeToText(type: ReminderType?): String? = type?.stored

    @TypeConverter
    fun textToReminderType(text: String?): ReminderType? =
        text?.let { stored -> ReminderType.entries.first { it.stored == stored } }

    @TypeConverter
    fun reminderSourceToText(source: ReminderSource?): String? = source?.stored

    @TypeConverter
    fun textToReminderSource(text: String?): ReminderSource? =
        text?.let { stored -> ReminderSource.entries.first { it.stored == stored } }
}
