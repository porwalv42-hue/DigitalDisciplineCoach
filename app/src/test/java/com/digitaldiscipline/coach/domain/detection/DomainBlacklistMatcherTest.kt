package com.digitaldiscipline.coach.domain.detection

import com.digitaldiscipline.coach.data.local.detection.BlacklistConfigParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DomainBlacklistMatcherTest {

    private val config = DomainBlacklistConfig(
        version = "test",
        blockedDomains = setOf("adult-test.invalid", "blocked-demo.invalid"),
        allowlistedDomains = setOf("wikipedia.org", "nih.gov"),
        blockedUrlKeywords = setOf("porn", "xxx", "hentai"),
    )

    @Test
    fun `matches exact domain and nested subdomains using strict dot boundaries`() {
        val exact = DomainBlacklistMatcher.matchDomain("adult-test.invalid", config)
        val sub = DomainBlacklistMatcher.matchDomain("cdn.mobile.adult-test.invalid", config)
        val falseLookalike = DomainBlacklistMatcher.matchDomain("notadult-test.invalid", config)

        assertTrue(exact is BlacklistMatchResult.BlockedByDomain)
        assertTrue(sub is BlacklistMatchResult.BlockedByDomain)
        assertEquals(BlacklistMatchResult.NotMatched, falseLookalike)
    }

    @Test
    fun `allowlist takes precedence over both domain blacklist and keyword rules`() {
        val overlappingConfig = config.copy(
            blockedDomains = config.blockedDomains + "health.nih.gov",
        )

        val domainMatch = DomainBlacklistMatcher.matchDomain("health.nih.gov", overlappingConfig)
        assertTrue(domainMatch is BlacklistMatchResult.Allowlisted)

        val wikiAnalysis = UrlAnalyzer.analyze("https://en.wikipedia.org/wiki/Pornography_addiction")
        val keywordMatch = DomainBlacklistMatcher.matchUrlKeywords(
            analysis = wikiAnalysis,
            pageTitleHint = "Pornography research article",
            config = overlappingConfig,
        )
        assertTrue(keywordMatch is BlacklistMatchResult.Allowlisted)
    }

    @Test
    fun `keyword matching uses exact tokens to avoid innocent substring false positives`() {
        val safeAnalysis = UrlAnalyzer.analyze("https://example.org/articles/classic-assessment")
        val safeMatch = DomainBlacklistMatcher.matchUrlKeywords(safeAnalysis, null, config)
        assertEquals(BlacklistMatchResult.NotMatched, safeMatch)

        val explicitAnalysis = UrlAnalyzer.analyze("https://example.org/watch/xxx/gallery")
        val explicitMatch = DomainBlacklistMatcher.matchUrlKeywords(explicitAnalysis, null, config)
        assertTrue(explicitMatch is BlacklistMatchResult.BlockedByKeyword)
        assertEquals(setOf("xxx"), (explicitMatch as BlacklistMatchResult.BlockedByKeyword).matchedKeywords)
    }

    @Test
    fun `bundled raw domain_blacklist json parses cleanly and contains valid entries`() {
        val candidates = listOf(
            File("src/main/res/raw/domain_blacklist.json"),
            File("app/src/main/res/raw/domain_blacklist.json"),
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Could not locate app/src/main/res/raw/domain_blacklist.json")

        val parsed = BlacklistConfigParser.parse(file.readText())
        assertTrue(parsed.version.isNotBlank())
        assertTrue(parsed.normalizedBlockedDomains.size >= 30)
        assertTrue(parsed.normalizedAllowlistedDomains.size >= 5)
        assertTrue(parsed.normalizedKeywords.size >= 10)
        assertTrue("adult-test.invalid" in parsed.normalizedBlockedDomains)
        assertTrue("wikipedia.org" in parsed.normalizedAllowlistedDomains)
    }
}
