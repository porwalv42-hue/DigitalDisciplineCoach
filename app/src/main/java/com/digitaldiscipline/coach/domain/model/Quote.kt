package com.digitaldiscipline.coach.domain.model

/**
 * Domain model representing a locally stored motivational quote.
 */
data class Quote(
    val id: Long = 0L,
    val text: String,
    val author: String? = null,
    val category: QuoteCategory,
    val isCustom: Boolean = false,
    val lastShownAtEpochMillis: Long? = null,
)
