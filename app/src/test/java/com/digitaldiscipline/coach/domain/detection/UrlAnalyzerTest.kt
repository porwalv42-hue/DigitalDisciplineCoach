package com.digitaldiscipline.coach.domain.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlAnalyzerTest {

    @Test
    fun `analyzes full https URL stripping www prefix and extracting registered domain and tokens`() {
        val result = UrlAnalyzer.analyze("https://www.video.blocked-demo.invalid:443/watch/calm-path?tag=focus#top")

        assertTrue(result.isValidCandidate)
        assertTrue(result.hasExplicitScheme)
        assertEquals("video.blocked-demo.invalid", result.normalizedHost)
        assertEquals("blocked-demo.invalid", result.registeredDomain)
        assertEquals(listOf("video"), result.subdomainLabels)
        assertEquals(listOf("watch", "calm", "path"), result.pathTokens)
        assertEquals(listOf("tag", "focus"), result.queryTokens)
    }

    @Test
    fun `analyzes bare browser address bar inputs without explicit scheme`() {
        val result = UrlAnalyzer.analyze("m.adult-test.invalid/videos/demo")

        assertTrue(result.isValidCandidate)
        assertFalse(result.hasExplicitScheme)
        assertEquals("adult-test.invalid", result.normalizedHost)
        assertEquals("adult-test.invalid", result.registeredDomain)
        assertTrue(result.pathTokens.contains("videos"))
    }

    @Test
    fun `ignores invisible formatting characters in browser address bar inputs`() {
        val result = UrlAnalyzer.analyze("\u200Emanporn.xxx")

        assertTrue(result.isValidCandidate)
        assertEquals("manporn.xxx", result.normalizedHost)
        assertEquals("manporn.xxx", result.registeredDomain)
    }

    @Test
    fun `handles multi-part public suffixes like co uk cleanly`() {
        val result = UrlAnalyzer.analyze("https://news.example.co.uk/health")

        assertTrue(result.isValidCandidate)
        assertEquals("news.example.co.uk", result.normalizedHost)
        assertEquals("example.co.uk", result.registeredDomain)
        assertEquals(listOf("news"), result.subdomainLabels)
    }

    @Test
    fun `rejects internal browser schemes localhost and plain multi-word search queries`() {
        assertFalse(UrlAnalyzer.analyze("about:blank").isValidCandidate)
        assertFalse(UrlAnalyzer.analyze("chrome://settings/privacy").isValidCandidate)
        assertFalse(UrlAnalyzer.analyze("file:///sdcard/notes.txt").isValidCandidate)
        assertFalse(UrlAnalyzer.analyze("http://localhost:8080/test").isValidCandidate)
        assertFalse(UrlAnalyzer.analyze("how to build daily discipline").isValidCandidate)
        assertFalse(UrlAnalyzer.analyze("").isValidCandidate)
    }
}
