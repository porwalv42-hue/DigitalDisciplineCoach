package com.digitaldiscipline.coach.domain.detection

import com.digitaldiscipline.coach.domain.model.DetectionSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentDetectionEngineTest {

    private val blacklistProvider = object : DomainBlacklistProvider {
        override fun getConfig(): DomainBlacklistConfig = DomainBlacklistConfig(
            version = "test",
            blockedDomains = setOf("adult-test.invalid"),
            allowlistedDomains = setOf("nih.gov"),
            blockedUrlKeywords = setOf("porn", "hentai"),
        )
    }

    @Test
    fun `blacklist hit intervenes immediately and cooldown suppresses rapid burst duplicates`() = runTest {
        val engine = ContentDetectionEngine(
            blacklistProvider = blacklistProvider,
            detectors = listOf(
                BlacklistDomainDetector(blacklistProvider),
                UrlKeywordDetector(blacklistProvider),
                AiClassifierContentDetector(NoOpAiContentClassifier()),
            ),
            cooldownWindowMillis = 5_000L,
        )

        val first = engine.evaluate(
            DetectionCandidate(
                rawUrlOrHost = "https://m.adult-test.invalid/home",
                source = DetectionSource.ACCESSIBILITY,
                browserPackageName = "com.android.chrome",
                observedAtEpochMillis = 10_000L,
            ),
        )
        assertTrue(first.shouldIntervene)
        assertFalse(first.suppressedByCooldown)
        assertEquals("adult-test.invalid", first.sanitizedDomain)
        assertEquals(BlacklistDomainDetector.DETECTOR_ID, first.winningSignal?.detectorId)

        // Burst 1 second later is suppressed by cooldown
        val burst = engine.evaluate(
            DetectionCandidate(
                rawUrlOrHost = "https://m.adult-test.invalid/page2",
                source = DetectionSource.ACCESSIBILITY,
                observedAtEpochMillis = 11_000L,
            ),
        )
        assertFalse(burst.shouldIntervene)
        assertTrue(burst.suppressedByCooldown)

        // After 5s cooldown expires, detection fires again
        val afterCooldown = engine.evaluate(
            DetectionCandidate(
                rawUrlOrHost = "https://m.adult-test.invalid/page3",
                source = DetectionSource.ACCESSIBILITY,
                observedAtEpochMillis = 15_500L,
            ),
        )
        assertTrue(afterCooldown.shouldIntervene)
        assertFalse(afterCooldown.suppressedByCooldown)
    }

    @Test
    fun `custom on-device AiContentClassifier plugs into engine seamlessly when available`() = runTest {
        val stubAiClassifier = object : AiContentClassifier {
            override val modelId: String = "litert-adult-classifier-v1"
            override val isAvailable: Boolean = true
            override suspend fun classify(request: AiClassificationRequest): AiClassificationResult =
                if (request.sanitizedDomain == "novel-mirror.example") {
                    AiClassificationResult(
                        isAdultContent = true,
                        confidence = 0.91f,
                        label = "adult_media",
                        modelId = modelId,
                    )
                } else {
                    AiClassificationResult(
                        isAdultContent = false,
                        confidence = 0.05f,
                        label = "safe",
                        modelId = modelId,
                    )
                }
        }

        val engine = ContentDetectionEngine(
            blacklistProvider = blacklistProvider,
            detectors = listOf(
                BlacklistDomainDetector(blacklistProvider),
                UrlKeywordDetector(blacklistProvider),
                AiClassifierContentDetector(stubAiClassifier),
            ),
        )

        val aiMatch = engine.evaluate(
            DetectionCandidate(
                rawUrlOrHost = "https://novel-mirror.example/stream",
                source = DetectionSource.BROWSER_MONITOR,
                observedAtEpochMillis = 1_000L,
            ),
        )
        assertTrue(aiMatch.shouldIntervene)
        assertEquals(AiClassifierContentDetector.DETECTOR_ID, aiMatch.winningSignal?.detectorId)
        assertEquals(0.91f, aiMatch.highestConfidence, 0.001f)

        // Allowlisted health domains stay safe even if AI classifier is active
        val allowlisted = engine.evaluate(
            DetectionCandidate(
                rawUrlOrHost = "https://www.nih.gov/research/porn-study",
                source = DetectionSource.ACCESSIBILITY,
                observedAtEpochMillis = 2_000L,
            ),
        )
        assertFalse(allowlisted.shouldIntervene)
    }

    @Test
    fun `known browser registry resolves default Android browsers and custom extensions`() {
        val custom = BrowserProfile(
            packageName = "org.custom.browser",
            displayName = "Custom Browser",
            urlBarViewIds = listOf("org.custom.browser:id/address"),
        )
        val registry = KnownBrowserRegistry(extraProfiles = listOf(custom))

        assertTrue(registry.isKnownBrowser("com.android.chrome"))
        assertTrue(registry.isKnownBrowser("org.mozilla.firefox"))
        assertTrue(registry.isKnownBrowser("org.custom.browser"))
        assertFalse(registry.isKnownBrowser("com.android.settings"))
    }
}
