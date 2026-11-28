package com.digitaldiscipline.coach.di

import com.digitaldiscipline.coach.data.local.detection.ResourceDomainBlacklistProvider
import com.digitaldiscipline.coach.domain.detection.AiClassifierContentDetector
import com.digitaldiscipline.coach.domain.detection.AiContentClassifier
import com.digitaldiscipline.coach.domain.detection.BlacklistDomainDetector
import com.digitaldiscipline.coach.domain.detection.BrowserRegistry
import com.digitaldiscipline.coach.domain.detection.ContentDetectionEngine
import com.digitaldiscipline.coach.domain.detection.ContentDetector
import com.digitaldiscipline.coach.domain.detection.DetectionRuntimeInspector
import com.digitaldiscipline.coach.domain.detection.DomainBlacklistProvider
import com.digitaldiscipline.coach.domain.detection.InterventionTrigger
import com.digitaldiscipline.coach.domain.detection.KnownBrowserRegistry
import com.digitaldiscipline.coach.domain.detection.NoOpAiContentClassifier
import com.digitaldiscipline.coach.domain.detection.UrlKeywordDetector
import com.digitaldiscipline.coach.protection.detection.AndroidDetectionRuntimeInspector
import com.digitaldiscipline.coach.protection.detection.LocalInterventionBus
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Dependency injection wiring for the modular Adult Content Detection Layer.
 *
 * Extension points:
 * - Swap [provideAiContentClassifier] to plug in an on-device LiteRT / TensorFlow Lite /
 *   ONNX classifier without changing any detection orchestration code.
 * - Extend [provideContentDetectors] to add custom [ContentDetector] strategies.
 * - Extend [provideBrowserRegistry] to recognize additional browser packages.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DetectionBindingsModule {

    @Binds
    @Singleton
    abstract fun bindDomainBlacklistProvider(
        impl: ResourceDomainBlacklistProvider,
    ): DomainBlacklistProvider

    @Binds
    @Singleton
    abstract fun bindInterventionTrigger(
        impl: LocalInterventionBus,
    ): InterventionTrigger

    @Binds
    @Singleton
    abstract fun bindDetectionRuntimeInspector(
        impl: AndroidDetectionRuntimeInspector,
    ): DetectionRuntimeInspector
}

@Module
@InstallIn(SingletonComponent::class)
object DetectionModule {

    @Provides
    @Singleton
    fun provideBrowserRegistry(): BrowserRegistry = KnownBrowserRegistry()

    /**
     * Future AI extension point: replace [NoOpAiContentClassifier] with an on-device
     * ML implementation returning `isAvailable = true`.
     */
    @Provides
    @Singleton
    fun provideAiContentClassifier(): AiContentClassifier = NoOpAiContentClassifier()

    @Provides
    @Singleton
    fun provideContentDetectors(
        blacklistProvider: DomainBlacklistProvider,
        aiContentClassifier: AiContentClassifier,
    ): List<@JvmSuppressWildcards ContentDetector> = listOf(
        BlacklistDomainDetector(blacklistProvider),
        UrlKeywordDetector(blacklistProvider),
        AiClassifierContentDetector(aiContentClassifier),
    )

    @Provides
    @Singleton
    fun provideContentDetectionEngine(
        blacklistProvider: DomainBlacklistProvider,
        detectors: List<@JvmSuppressWildcards ContentDetector>,
    ): ContentDetectionEngine = ContentDetectionEngine(
        blacklistProvider = blacklistProvider,
        detectors = detectors,
    )
}
