package com.digitaldiscipline.coach.data.local.quotes

import android.content.Context
import com.digitaldiscipline.coach.R
import com.digitaldiscipline.coach.core.common.IoDispatcher
import com.digitaldiscipline.coach.domain.model.Quote
import com.digitaldiscipline.coach.domain.repository.QuoteCatalogProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Loads the bundled motivational quotes catalog from `res/raw/quotes_catalog.json`.
 */
@Singleton
class ResourceQuoteCatalogDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : QuoteCatalogProvider {

    @Volatile
    private var cachedQuotes: List<Quote>? = null

    override suspend fun loadBundledQuotes(): List<Quote> {
        cachedQuotes?.let { return it }
        return withContext(ioDispatcher) {
            cachedQuotes?.let { return@withContext it }
            val rawJson = context.resources
                .openRawResource(R.raw.quotes_catalog)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            QuoteCatalogParser.parse(rawJson).also { parsed ->
                cachedQuotes = parsed
            }
        }
    }
}
