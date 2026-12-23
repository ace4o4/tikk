package com.tikk.app.data.db

import androidx.room.TypeConverter
import com.tikk.app.data.entities.RecurrenceExceptionType
import com.tikk.app.data.entities.RecurrenceFrequency
import java.time.LocalDate

class Converters {
    @TypeConverter
    fun fromLocalDate(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun toLocalDate(epochDay: Long?): LocalDate? = epochDay?.let { LocalDate.ofEpochDay(it) }

    @TypeConverter
    fun fromRecurrenceFrequency(freq: RecurrenceFrequency?): String? = freq?.name

    @TypeConverter
    fun toRecurrenceFrequency(value: String?): RecurrenceFrequency? =
        value?.let { runCatching { RecurrenceFrequency.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromRecurrenceExceptionType(type: RecurrenceExceptionType?): String? = type?.name

    @TypeConverter
    fun toRecurrenceExceptionType(value: String?): RecurrenceExceptionType? =
        value?.let { runCatching { RecurrenceExceptionType.valueOf(it) }.getOrNull() }
}

