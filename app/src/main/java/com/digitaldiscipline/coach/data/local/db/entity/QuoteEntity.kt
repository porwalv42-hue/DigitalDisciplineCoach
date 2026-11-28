package com.digitaldiscipline.coach.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.digitaldiscipline.coach.domain.model.QuoteCategory

/**
 * Room table storing categorized motivational quotes locally.
 *
 * A unique index on [text] guarantees idempotent catalog seeding in Prompt 04.
 */
@Entity(
    tableName = "quotes",
    indices = [
        Index(value = ["category"]),
        Index(value = ["text"], unique = true),
    ],
)
data class QuoteEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,
    @ColumnInfo(name = "text")
    val text: String,
    @ColumnInfo(name = "author")
    val author: String? = null,
    @ColumnInfo(name = "category")
    val category: QuoteCategory,
    @ColumnInfo(name = "is_custom")
    val isCustom: Boolean = false,
    @ColumnInfo(name = "last_shown_at_epoch_millis")
    val lastShownAtEpochMillis: Long? = null,
)
