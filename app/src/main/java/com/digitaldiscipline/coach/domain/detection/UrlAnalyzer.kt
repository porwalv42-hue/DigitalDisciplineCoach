package com.digitaldiscipline.coach.domain.detection

import java.net.URI
import java.util.Locale

/**
 * Pure-Kotlin URL & hostname analyzer designed for on-device browser address bars
 * and DNS hostname inspection.
 *
 * Normalizes hosts, rejects non-web/internal schemes (`about:`, `chrome:`, `file:`,
 * localhost), extracts registered apex domains, and tokenizes path/query components
 * cleanly for downstream rule and future AI classifiers.
 */
object UrlAnalyzer {

    private const val MAX_DOMAIN_LENGTH: Int = 253
    private val NON_WEB_SCHEMES: Set<String> = setOf(
        "about",
        "chrome",
        "chrome-extension",
        "content",
        "data",
        "edge",
        "file",
        "intent",
        "javascript",
        "mailto",
        "tel",
        "view-source",
    )

    private val MULTI_PART_PUBLIC_SUFFIXES: Set<String> = setOf(
        "co.uk",
        "org.uk",
        "ac.uk",
        "gov.uk",
        "com.au",
        "net.au",
        "org.au",
        "co.in",
        "org.in",
        "co.jp",
        "ne.jp",
        "co.nz",
        "com.br",
        "com.mx",
        "com.tr",
        "co.za",
    )

    private val COMMON_MOBILE_PREFIXES: Set<String> = setOf("www", "m", "mobile")
    private val HOST_LABEL_REGEX: Regex = Regex("^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$")
    private val TOKEN_SPLIT_REGEX: Regex = Regex("[^a-z0-9]+")

    fun analyze(rawInput: String): UrlAnalysisResult {
        val trimmed = rawInput
            .filterNot { Character.getType(it) == Character.FORMAT.toInt() }
            .trim()
        if (trimmed.isEmpty() || trimmed.contains('\n') || trimmed.contains('\r')) {
            return UrlAnalysisResult.INVALID
        }

        // Ignore plain multi-word search queries lacking a scheme or dot-delimited hostname
        val firstToken = trimmed.substringBefore(' ')
        if (trimmed.contains(' ') && !firstToken.contains("://")) {
            return UrlAnalysisResult.INVALID
        }

        val schemeMatch = Regex("^([a-zA-Z][a-zA-Z0-9+.-]*):").find(trimmed)
        val explicitScheme = schemeMatch?.groupValues?.get(1)?.lowercase(Locale.US)
        if (explicitScheme != null) {
            if (explicitScheme in NON_WEB_SCHEMES) return UrlAnalysisResult.INVALID
            if (explicitScheme != "http" && explicitScheme != "https") return UrlAnalysisResult.INVALID
        }

        val normalizedCandidate = if (explicitScheme != null) trimmed else "https://$trimmed"
        val parsed = parseUriParts(normalizedCandidate)
        val rawHost = parsed.host
            .trim()
            .lowercase(Locale.US)
            .trim('.')
            .take(MAX_DOMAIN_LENGTH)

        if (!isValidWebHost(rawHost)) {
            return UrlAnalysisResult.INVALID
        }

        val canonicalHost = stripCommonWebPrefix(rawHost)
        val registeredDomain = extractRegisteredDomain(canonicalHost)
        val subdomainLabels = extractSubdomainLabels(
            host = canonicalHost,
            registeredDomain = registeredDomain,
        )

        return UrlAnalysisResult(
            normalizedHost = canonicalHost,
            registeredDomain = registeredDomain,
            subdomainLabels = subdomainLabels,
            pathTokens = tokenize(parsed.path),
            queryTokens = tokenize(parsed.query),
            hasExplicitScheme = explicitScheme != null,
            isValidCandidate = true,
        )
    }

    fun tokenize(text: String?): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        return text
            .lowercase(Locale.US)
            .split(TOKEN_SPLIT_REGEX)
            .filter { it.length >= 2 }
    }

    private fun stripCommonWebPrefix(host: String): String {
        val labels = host.split('.')
        if (labels.size <= 2) return host
        val first = labels.first()
        return if (first in COMMON_MOBILE_PREFIXES) {
            labels.drop(1).joinToString(".")
        } else {
            host
        }
    }

    private fun extractRegisteredDomain(host: String): String {
        val labels = host.split('.')
        if (labels.size <= 2) return host
        val lastTwo = labels.takeLast(2).joinToString(".")
        return if (lastTwo in MULTI_PART_PUBLIC_SUFFIXES && labels.size >= 3) {
            labels.takeLast(3).joinToString(".")
        } else {
            lastTwo
        }
    }

    private fun extractSubdomainLabels(host: String, registeredDomain: String): List<String> {
        if (host == registeredDomain) return emptyList()
        val prefix = host.removeSuffix(".$registeredDomain")
        if (prefix.isBlank() || prefix == host) return emptyList()
        return prefix.split('.').filter { it.isNotBlank() }
    }

    private fun isValidWebHost(host: String): Boolean {
        if (host.isEmpty() || !host.contains('.')) return false
        if (host == "localhost" || host.endsWith(".local")) return false

        val labels = host.split('.')
        if (labels.size < 2) return false
        val tld = labels.last()
        if (tld.length < 2 || tld.all { it.isDigit() }) return false

        return labels.all { label -> HOST_LABEL_REGEX.matches(label) }
    }

    private data class ParsedUriParts(
        val host: String,
        val path: String?,
        val query: String?,
    )

    private fun parseUriParts(candidate: String): ParsedUriParts {
        val uriResult = runCatching { URI(candidate) }.getOrNull()
        if (uriResult != null && !uriResult.host.isNullOrBlank()) {
            return ParsedUriParts(
                host = uriResult.host,
                path = uriResult.rawPath,
                query = uriResult.rawQuery,
            )
        }

        // Manual fallback for partially encoded browser address bar inputs
        val withoutScheme = candidate.substringAfter("://", candidate)
        val withoutFragment = withoutScheme.substringBefore('#')
        val query = withoutFragment.substringAfter('?', "").ifEmpty { null }
        val authorityAndPath = withoutFragment.substringBefore('?')
        val authority = authorityAndPath.substringBefore('/')
        val path = if (authorityAndPath.contains('/')) {
            authorityAndPath.substringAfter('/')
        } else {
            null
        }
        val hostWithoutCreds = authority.substringAfterLast('@')
        val hostWithoutPort = hostWithoutCreds.substringBefore(':')

        return ParsedUriParts(
            host = hostWithoutPort,
            path = path,
            query = query,
        )
    }
}
