# Digital Discipline Coach — Content Detection Engine Architecture

## 1. Overview & Design Goals

Prompt 08 establishes the **Adult Content Detection Layer** for Digital Discipline Coach. It is designed around four core engineering goals:

1. **Modular & Extensible**: Monitoring sources (Accessibility browser monitoring, local VPN DNS inspection) are decoupled from URL parsing, rule matching, and downstream interventions via pure-Kotlin domain contracts.
2. **Future AI-Ready**: An explicit `AiContentClassifier` strategy is already wired into the detection pipeline (`AiClassifierContentDetector` + `NoOpAiContentClassifier`), allowing an offline ML model (LiteRT / TensorFlow Lite / ONNX Runtime) to drop in with a single Hilt binding change.
3. **Strictly Local & Privacy-Preserving**: Zero `INTERNET` permission, zero analytics, zero cloud sync. Raw browsing URLs, paths, query strings, and page titles are analyzed transiently in memory and **never persisted**; only sanitized hostnames are retained locally in Room for the configured retention window (default 30 days, user-clearable).
4. **Non-Punitive Streak Integrity**: Per product rules, detected or blocked adult-content attempts **never** call `RecordStreakRelapseUseCase` and never reset the user's streak.

---

## 2. End-to-End Detection Pipeline

```text
┌──────────────────────────────────────────────────────────────────────────────┐
│                         On-Device Signal Sources                             │
│                                                                              │
│  [CoachAccessibilityService] ──► [AccessibilityBrowserMonitor]               │
│       (BrowserRegistry + AccessibilityUrlExtractor, 350ms burst throttle)    │
│                                                                              │
│  [CoachVpnService (BIND_VPN_SERVICE)] ──► [DnsPacketInspector (RFC 1035)]    │
│       (Local TUN DNS query parser + extensible VpnPacketHandler)             │
└───────────────────────────────────────┬──────────────────────────────────────┘
                                        │ DetectionCandidate
                                        ▼
                       [EvaluateDetectedContentUseCase]
                         1. Check ProtectionStatus (no-op if paused)
                                        │
                                        ▼
                           [ContentDetectionEngine]
                         2. UrlAnalyzer.analyze(rawUrlOrHost)
                         3. Allowlist-first guard (prevents false positives)
                         4. Priority-ordered ContentDetector plugins:
                              • BlacklistDomainDetector (priority 100, conf 1.0)
                              • UrlKeywordDetector      (priority 60,  conf 0.80–0.90)
                              • AiClassifierContentDetector (priority 40, future ML)
                              • Custom ContentDetector plugins
                         5. Confidence threshold (>= 0.75) + 5s per-domain cooldown
                                        │ DetectionDecision (shouldIntervene = true)
                                        ▼
          ┌───────────────────────────────────────────────────────────┐
          │ • Room `detected_content_events` (sanitized host ONLY)    │
          │ • Auto-prune expired events (> detectionEventRetentionDays)│
          │ • Streak state UNTOUCHED                                  │
          │ • InterventionTrigger ──► LocalInterventionBus (Prompt 09)│
          └───────────────────────────────────────────────────────────┘
```

---

## 3. Core Components

| Layer | File | Responsibility |
| --- | --- | --- |
| Domain | `domain/detection/DetectionModels.kt` | Transient `UrlAnalysisResult`, `DetectionCandidate`, `DetectionSignal`, `DetectionDecision`, and `BrowserProfile`. |
| Domain | `domain/detection/UrlAnalyzer.kt` | Normalizes URLs & bare address-bar inputs, rejects internal schemes (`about:`, `chrome:`, `file:`, `localhost`, multi-word search queries), extracts registered apex domains (handling multi-part suffixes like `co.uk`), and tokenizes path/query terms. |
| Domain | `domain/detection/DomainBlacklist.kt` | `DomainBlacklistConfig`, `DomainBlacklistProvider`, and `DomainBlacklistMatcher` with allowlist-first precedence, strict dot-boundary subdomain matching (`notblocked.invalid` never matches `blocked.invalid`), and exact word-boundary keyword tokens. |
| Domain | `domain/detection/ContentDetector.kt` | `ContentDetector` strategy interface, `AiContentClassifier` + `NoOpAiContentClassifier`, `BlacklistDomainDetector`, `UrlKeywordDetector`, and `AiClassifierContentDetector`. |
| Domain | `domain/detection/BrowserRegistry.kt` | `BrowserRegistry` and `KnownBrowserRegistry` covering 15 major Android browser packages (Chrome channels, Firefox/Focus, Edge, Brave, Samsung Internet, Opera/Mini, DuckDuckGo, Vivaldi, Kiwi) and their URL address-bar view IDs. |
| Domain | `domain/detection/ContentDetectionEngine.kt` | Orchestrates URL analysis, allowlist guard, prioritized detectors, threshold gating, and per-domain cooldown deduplication. |
| Domain | `domain/detection/InterventionTrigger.kt` & `DetectionRuntimeInspector.kt` | Pure-domain event trigger (`TriggeredIntervention`, `InterventionTrigger`), UI telemetry snapshot (`DetectionSystemOverview`), and runtime status contract. |
| Domain Use Cases | `domain/usecase/EvaluateDetectedContentUseCase.kt`, `ObserveDetectionOverviewUseCase.kt`, `ClearDetectedEventsUseCase.kt` | End-to-end protection gating, sanitized persistence, automatic retention pruning, reactive UI overview, and user-initiated log clearing. |
| Local Data | `res/raw/domain_blacklist.json`, `data/local/detection/BlacklistConfigParser.kt`, `ResourceDomainBlacklistProvider.kt` | Configurable bundled JSON blacklist/allowlist/keyword catalog parsed via pure Kotlin (no `org.json` dependency) with thread-safe runtime override hooks. |
| Android Platform | `protection/detection/AccessibilityUrlExtractor.kt`, `AccessibilityBrowserMonitor.kt` | Fast view-ID address-bar extraction + bounded fallback tree walk wired into `CoachAccessibilityService` at startup in `DigitalDisciplineApplication`. |
| Android Platform | `protection/detection/DnsPacketInspector.kt`, `CoachVpnService.kt` | RFC-1035 IPv4/UDP port-53 DNS query extractor and non-root `VpnService` foundation (`BIND_VPN_SERVICE`, `exported="false"`, zero `INTERNET` permission). |
| Android Platform | `protection/detection/LocalInterventionBus.kt`, `AndroidDetectionRuntimeInspector.kt` | In-process `SharedFlow`/`StateFlow` + listener bridge for Prompt 09 and runtime service connectivity adapter. |
| DI & UI | `di/DetectionModule.kt`, `presentation/feature/detection/DetectionStatusViewModel.kt`, `DetectionStatusScreen.kt` | Hilt wiring and calm **Content Detection** dashboard reachable from **Settings**. |

---

## 4. Clear Developer Extension Points

### Extension Point 1: Updating or Extending the Local Domain Blacklist
- **Static resource edits**: Update `app/src/main/res/raw/domain_blacklist.json` (`blocked_domains`, `allowlisted_domains`, `blocked_url_keywords`). Synthetic test domains (`adult-test.invalid`, `blocked-demo.invalid`) are included for safe local QA without navigating to real adult websites.
- **Runtime or Room-backed lists**: Call `ResourceDomainBlacklistProvider.addCustomBlockedDomain(...)` / `addCustomAllowlistedDomain(...)` or bind a Room-backed `DomainBlacklistProvider` in `DetectionBindingsModule`.

### Extension Point 2: Adding a Custom `ContentDetector`
1. Implement `ContentDetector` (`id`, `priority`, `suspend fun evaluate(candidate, analysis): DetectionSignal`).
2. Add it to `DetectionModule.provideContentDetectors(...)`. The engine automatically sorts detectors by descending `priority` and aggregates the highest matching confidence against `interventionThreshold`.

### Extension Point 3: Plugging In a Future On-Device AI / ML Classifier
1. Implement `AiContentClassifier`:
   ```kotlin
   class LiteRtAdultContentClassifier @Inject constructor(...) : AiContentClassifier {
       override val modelId: String = "litert-url-text-v1"
       override val isAvailable: Boolean = true
       override suspend fun classify(request: AiClassificationRequest): AiClassificationResult {
           // Run strictly on-device inference over request.sanitizedDomain,
           // request.contentTokens, and request.pageTitleHint.
       }
   }
   ```
2. Swap `NoOpAiContentClassifier()` in `DetectionModule.provideAiContentClassifier()`. No changes to `ContentDetectionEngine`, Accessibility monitoring, VPN inspection, or persistence are required.

### Extension Point 4: Supporting Additional Android Browsers
- Pass extra `BrowserProfile(packageName, displayName, urlBarViewIds)` entries into `KnownBrowserRegistry(extraProfiles = ...)` inside `DetectionModule.provideBrowserRegistry()`.

### Extension Point 5: Extending the Local VPN DNS Foundation
- `CoachVpnService` provides `CoachVpnService.setCustomPacketHandler(VpnPacketHandler)` so future network builds can upgrade from local DNS query inspection (`DnsPacketInspector`) to a full local DNS sinkhole or TLS SNI inspector without rewriting TUN interface lifecycle or `onRevoke()` handling.
- Note on current foundation behavior: Because the app intentionally omits `android.permission.INTERNET` for strict offline privacy, `CoachVpnService` inspects DNS packets directed to its isolated local DNS address (`10.215.173.2/32`) without opening external upstream sockets. A future full forwarding DNS sinkhole build would require explicit user-approved DNS forwarding and opt-in networking architecture.

### Extension Point 6: Subscribing Prompt 09's Full-Screen Intervention Overlay
- Prompt 09 can either:
  - Collect `LocalInterventionBus.interventions` (`SharedFlow<TriggeredIntervention>`), OR
  - Register a callback via `LocalInterventionBus.registerListener { intervention -> ... }`, OR
  - Bind a custom `InterventionTrigger` in `DetectionBindingsModule`.

---

## 5. Privacy & Platform Notes

- **Zero External Transmission**: `AndroidManifest.xml` does not request `android.permission.INTERNET`. All URL parsing, blacklist matching, DNS packet inspection, and future ML inference execute strictly on-device.
- **No Raw URL Persistence**: `EvaluateDetectedContentUseCase` records only `decision.sanitizedDomain` (and `DetectedEventRepositoryImpl` applies `DomainSanitizer.extractHostOnly(...)` again as defense-in-depth).
- **Android Browser Constraints**: Private/Incognito tabs and browser UI updates can occasionally change view resource IDs; `AccessibilityUrlExtractor` mitigates this with a strictly bounded fallback tree walk (`MAX_TRAVERSAL_DEPTH = 10`, `MAX_VISITED_NODES = 120`) while keeping CPU overhead low.
