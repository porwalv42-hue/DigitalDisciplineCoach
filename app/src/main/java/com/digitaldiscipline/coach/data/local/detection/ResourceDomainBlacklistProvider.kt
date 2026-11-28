package com.digitaldiscipline.coach.data.local.detection

import android.content.Context
import com.digitaldiscipline.coach.R
import com.digitaldiscipline.coach.domain.detection.DomainBlacklistConfig
import com.digitaldiscipline.coach.domain.detection.DomainBlacklistProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.CopyOnWriteArraySet
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Loads the bundled on-device blacklist from `res/raw/domain_blacklist.json` and
 * supports thread-safe runtime domain additions for developer testing or future
 * user-managed custom lists.
 */
@Singleton
class ResourceDomainBlacklistProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : DomainBlacklistProvider {

    private val baseConfig: DomainBlacklistConfig by lazy {
        runCatching {
            context.resources.openRawResource(R.raw.domain_blacklist).bufferedReader().use { reader ->
                BlacklistConfigParser.parse(reader.readText())
            }
        }.getOrDefault(DomainBlacklistConfig())
    }

    private val extraBlockedDomains = CopyOnWriteArraySet<String>()
    private val extraAllowlistedDomains = CopyOnWriteArraySet<String>()
    private val extraKeywords = CopyOnWriteArraySet<String>()

    override fun getConfig(): DomainBlacklistConfig {
        val base = baseConfig
        if (extraBlockedDomains.isEmpty() && extraAllowlistedDomains.isEmpty() && extraKeywords.isEmpty()) {
            return base
        }
        return base.copy(
            blockedDomains = base.blockedDomains + extraBlockedDomains,
            allowlistedDomains = base.allowlistedDomains + extraAllowlistedDomains,
            blockedUrlKeywords = base.blockedUrlKeywords + extraKeywords,
        )
    }

    fun addCustomBlockedDomain(domain: String) {
        if (domain.isNotBlank()) extraBlockedDomains.add(domain.trim())
    }

    fun addCustomAllowlistedDomain(domain: String) {
        if (domain.isNotBlank()) extraAllowlistedDomains.add(domain.trim())
    }

    fun addCustomKeyword(keyword: String) {
        if (keyword.isNotBlank()) extraKeywords.add(keyword.trim())
    }

    fun clearRuntimeOverrides() {
        extraBlockedDomains.clear()
        extraAllowlistedDomains.clear()
        extraKeywords.clear()
    }
}
