package com.digitaldiscipline.coach.domain.detection

import java.util.Locale

/**
 * Declarative configuration describing blocked domains, allowlisted domains,
 * and word-boundary URL path/subdomain keyword tokens.
 */
data class DomainBlacklistConfig(
    val version: String = "1.0.0",
    val blockedDomains: Set<String> = emptySet(),
    val allowlistedDomains: Set<String> = emptySet(),
    val blockedUrlKeywords: Set<String> = emptySet(),
) {
    val normalizedBlockedDomains: Set<String> = blockedDomains.mapToNormalizedSet()
    val normalizedAllowlistedDomains: Set<String> = allowlistedDomains.mapToNormalizedSet()
    val normalizedKeywords: Set<String> = blockedUrlKeywords
        .map { it.trim().lowercase(Locale.US) }
        .filter { it.length >= 3 }
        .toSet()

    private fun Set<String>.mapToNormalizedSet(): Set<String> =
        asSequence()
            .map {
                it.trim()
                    .lowercase(Locale.US)
                    .removePrefix("www.")
                    .trim('.')
            }
            .filter { it.isNotEmpty() && it.contains('.') }
            .toSet()
}

/**
 * Extension point providing the active local [DomainBlacklistConfig].
 *
 * Developers can supply bundled resource blacklists, locally synced Room rules,
 * or test fixtures by implementing this interface.
 */
interface DomainBlacklistProvider {
    fun getConfig(): DomainBlacklistConfig
}

/**
 * Result of matching an analyzed URL against [DomainBlacklistConfig].
 */
sealed interface BlacklistMatchResult {
    data object NotMatched : BlacklistMatchResult
    data class Allowlisted(val matchedRule: String) : BlacklistMatchResult
    data class BlockedByDomain(val matchedRule: String) : BlacklistMatchResult
    data class BlockedByKeyword(val matchedKeywords: Set<String>) : BlacklistMatchResult
}

/**
 * Pure-Kotlin domain & token matcher enforcing dot-boundary suffix matching
 * and allowlist-first precedence to minimize false positives.
 */
object DomainBlacklistMatcher {

    fun matchDomain(
        host: String,
        config: DomainBlacklistConfig,
    ): BlacklistMatchResult {
        val normalizedHost = host.trim().lowercase(Locale.US).removePrefix("www.").trim('.')
        if (normalizedHost.isEmpty()) return BlacklistMatchResult.NotMatched

        findMatchingRule(normalizedHost, config.normalizedAllowlistedDomains)?.let { allowed ->
            return BlacklistMatchResult.Allowlisted(allowed)
        }

        findMatchingRule(normalizedHost, config.normalizedBlockedDomains)?.let { blocked ->
            return BlacklistMatchResult.BlockedByDomain(blocked)
        }

        return BlacklistMatchResult.NotMatched
    }

    fun matchUrlKeywords(
        analysis: UrlAnalysisResult,
        pageTitleHint: String?,
        config: DomainBlacklistConfig,
        pageUrl: String? = null,
    ): BlacklistMatchResult {
        if (!analysis.isValidCandidate) return BlacklistMatchResult.NotMatched

        findMatchingRule(analysis.normalizedHost, config.normalizedAllowlistedDomains)?.let { allowed ->
            return BlacklistMatchResult.Allowlisted(allowed)
        }

        val candidateTokens = buildSet {
            addAll(analysis.allContentTokens)
            addAll(UrlAnalyzer.tokenize(pageTitleHint))
        }

        var matched = candidateTokens.intersect(config.normalizedKeywords)
        for (token in config.normalizedKeywords) {
            if (pageUrl?.contains(token) == true) {
                matched += token
                break
            }
        }
        return if (matched.isNotEmpty()) {
            BlacklistMatchResult.BlockedByKeyword(matched)
        } else {
            BlacklistMatchResult.NotMatched
        }
    }

    /**
     * Checks exact domain match (`host == rule`) or strict dot-boundary subdomain match
     * (`host.endsWith(".$rule")`), guaranteeing `notblocked.com` never matches `blocked.com`.
     */
    fun findMatchingRule(normalizedHost: String, rules: Set<String>): String? {
        if (normalizedHost in rules) return normalizedHost

        var dotIndex = normalizedHost.indexOf('.')
        while (dotIndex != -1 && dotIndex < normalizedHost.lastIndex) {
            val suffix = normalizedHost.substring(dotIndex + 1)
            if (suffix in rules) return suffix
            dotIndex = normalizedHost.indexOf('.', dotIndex + 1)
        }
        return null
    }
}
