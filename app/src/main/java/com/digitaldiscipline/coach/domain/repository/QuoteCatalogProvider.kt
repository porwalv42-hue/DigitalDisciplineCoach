package com.digitaldiscipline.coach.domain.repository

import com.digitaldiscipline.coach.domain.model.Quote

/**
 * Provides the bundled motivational quotes catalog stored in application resources
 * so the domain seeding use case remains independent of Android resource APIs.
 */
fun interface QuoteCatalogProvider {
    suspend fun loadBundledQuotes(): List<Quote>
}
