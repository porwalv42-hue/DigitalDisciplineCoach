package com.digitaldiscipline.coach.data.local.privacy

import java.net.URI
import java.util.Locale

/**
 * Privacy-by-design sanitizer ensuring raw browsing URLs, paths, query parameters,
 * credentials, and fragments are stripped before any local event record is stored.
 */
object DomainSanitizer {

    private const val MAX_DOMAIN_LENGTH: Int = 253
    private const val UNKNOWN_DOMAIN: String = "unknown"

    fun extractHostOnly(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return UNKNOWN_DOMAIN

        val candidate = if (trimmed.contains("://")) trimmed else "https://$trimmed"
        val extractedHost = runCatching {
            val uri = URI(candidate)
            uri.host ?: extractAuthorityFallback(uri.rawAuthority ?: trimmed)
        }.getOrElse {
            extractAuthorityFallback(trimmed)
        }

        val normalized = extractedHost
            .trim()
            .lowercase(Locale.US)
            .removePrefix("www.")
            .trim('.')
            .take(MAX_DOMAIN_LENGTH)

        return normalized.ifEmpty { UNKNOWN_DOMAIN }
    }

    private fun extractAuthorityFallback(input: String): String {
        val withoutScheme = input.substringAfter("://", input)
        val authority = withoutScheme
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
        val withoutCredentials = authority.substringAfterLast('@')
        return withoutCredentials.substringBefore(':')
    }
}
