package com.digitaldiscipline.coach.data.local.db.converter

import androidx.room.TypeConverter
import com.digitaldiscipline.coach.domain.model.DetectionSource
import com.digitaldiscipline.coach.domain.model.QuoteCategory
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Room type converters translating Java Time and domain enum values into stable,
 * human-readable SQLite TEXT values.
 */
class CoachTypeConverters {

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun fromDayOfWeek(value: DayOfWeek): String = value.name

    @TypeConverter
    fun toDayOfWeek(value: String): DayOfWeek = DayOfWeek.valueOf(value)

    @TypeConverter
    fun fromQuoteCategory(value: QuoteCategory): String = value.name

    @TypeConverter
    fun toQuoteCategory(value: String): QuoteCategory = QuoteCategory.valueOf(value)

    @TypeConverter
    fun fromDetectionSource(value: DetectionSource): String = value.name

    @TypeConverter
    fun toDetectionSource(value: String): DetectionSource = DetectionSource.valueOf(value)
}
