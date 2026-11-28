package com.digitaldiscipline.coach.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.digitaldiscipline.coach.domain.model.DetectionSource
import java.time.LocalDate

/**
 * Strictly on-device log of blocked adult-content attempts storing only the sanitized
 * domain hostname (never raw browsing URLs, paths, or query parameters).
 */
@Entity(
    tableName = "detected_content_events",
    indices = [
        Index(value = ["detected_at_epoch_millis"]),
        Index(value = ["detected_local_date"]),
    ],
)
data class DetectedContentEventEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "detected_at_epoch_millis")
    val detectedAtEpochMillis: Long,
    @ColumnInfo(name = "detected_local_date")
    val detectedLocalDate: LocalDate,
    @ColumnInfo(name = "matched_domain")
    val matchedDomain: String,
    @ColumnInfo(name = "source")
    val source: DetectionSource,
    @ColumnInfo(name = "intervention_shown")
    val interventionShown: Boolean,
)
