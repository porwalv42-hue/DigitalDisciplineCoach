# Digital Discipline Coach — Full-Screen Intervention Experience Design

## 1. Emotional & Visual Design Philosophy

Moments of digital impulse happen quickly. A punitive, harsh, or fear-driven block screen increases stress and makes relapse more likely. Digital Discipline Coach treats every intervention as a **calm, grounding breath**:

- **Nature-Inspired Canvas (`NatureInterventionBackdrop`)**: Full-bleed alpine sky gradient, layered mountain silhouettes, and a gently animated rising-sun **breathing halo** (slow 3.6s expand / 3.6s settle cycle) that naturally cues deep breathing without heavy raster assets.
- **Zero Shame, Guilt, or Fear**: Copy focuses exclusively on dignity, calm clarity, and self-respect (*"Breathe in. Choose your calm."*).
- **Random Motivational Reflection**: Pulls a fresh, non-repeating quote from the local 100-quote library (`PrepareInterventionContentUseCase` → `GetRandomQuoteUseCase`), with an inline **Another reflection** control if the user wants an extra moment to settle.
- **Streak Encouragement**: Explicitly reminds the user that **blocked attempts never reset their streak** (*"Your X-day streak stays protected"*), reinforcing positive momentum.
- **Healthy Redirection Suggestions**: Surfaces 3 positive micro-habits (`HealthyActionCatalog`: slow breathing first, paired with movement, hydration, stretching, family connection, or reading).
- **Theme Continuity**: Automatically honors the user's saved **Alpine Dawn Light**, **Quiet Forest Night Dark**, or **System** theme preference from DataStore.

---

## 2. Dual-Layer Android 12–16 Delivery Architecture

Android 15 and Android 16 (API 35–36, matching our `targetSdk = 36`) enforce strict Background Activity Launch (BAL) rules — holding `SYSTEM_ALERT_WINDOW` alone no longer exempts a background `startActivity()` unless a visible overlay window is rendered. Our architecture handles Android 12–16 reliably using a layered delivery strategy:

```text
[EvaluateDetectedContentUseCase] (Prompt 08)
        │  TriggeredIntervention
        ▼
[LocalInterventionBus] ──► [InterventionCoordinator] (registered in Application.onCreate)
        │
        ├─ 1. SessionInterruptionController.interruptBrowsingSession()
        │       └─ CoachAccessibilityService (GLOBAL_ACTION_BACK + GLOBAL_ACTION_HOME)
        │
        ├─ 2. PrepareInterventionContentUseCase()
        │       └─ Random Quote + Intact Streak + 3 Healthy Habit Suggestions
        │
        ├─ 3A. Primary Path (SYSTEM_ALERT_WINDOW granted):
        │       └─ InterventionOverlayManager (TYPE_APPLICATION_OVERLAY ComposeView)
        │            • Hosted by leak-free OverlayLifecycleOwner
        │            • Immediate full-screen display on Android 12–16 (no BAL block)
        │            • Hardware Back key captured → routes to Return to Home Screen
        │
        └─ 3B. Fallback & Preview Path (Overlay permission not granted or user preview):
                └─ InterventionActivity (singleTask, excludeFromRecents="true", taskAffinity="")
                     • Shared InterventionScreen Compose UI
                     • BackHandler(enabled = true) → routes to Return to Home Screen
```

---

## 3. Session Interruption & Safe Exit Behavior

Closing the intervention **never** drops the user directly back onto the blocked webpage:

| User Action | Live Detection Behavior | Preview Mode Behavior |
| --- | --- | --- |
| **Return to Home Screen** (Primary CTA) | Dismisses overlay / finishes task (`finishAndRemoveTask()`), triggers Accessibility `GLOBAL_ACTION_BACK` + `GLOBAL_ACTION_HOME`, and launches `Intent(ACTION_MAIN, CATEGORY_HOME)` so the user lands cleanly on the device Home screen. | Cleanly closes preview `InterventionActivity` and returns to the Content Detection screen. |
| **Open Digital Discipline Coach** (Secondary CTA) | Interrupts browser session, closes overlay/activity, and launches `MainActivity` (`FLAG_ACTIVITY_NEW_TASK \| FLAG_ACTIVITY_CLEAR_TOP`) to the Coach Home dashboard. | Cleanly closes preview `InterventionActivity`. |
| **Hardware / Gesture Back** | Captured by `FrameLayout.dispatchKeyEvent(KEYCODE_BACK)` (overlay) or `BackHandler(enabled = true)` (Activity) and routed directly to **Return to Home Screen** so Back cannot bypass the block. | Closes preview cleanly. |

---

## 4. Component Map

| Layer | File | Role |
| --- | --- | --- |
| Domain | `domain/intervention/InterventionModels.kt` | `HealthyActionType`, `InterventionExitAction`, `InterventionContent`. |
| Domain | `domain/intervention/HealthyActionCatalog.kt` | Pure-Kotlin selector returning 3 calm replacement habits (prioritizing breathwork). |
| Domain Use Case | `domain/usecase/PrepareInterventionContentUseCase.kt` | Loads random non-repeating quote, intact streak count, and healthy suggestions without modifying streak state. |
| Presentation | `presentation/components/NatureInterventionArt.kt` | Animated breathing-sun + layered mountain `NatureInterventionBackdrop`. |
| Presentation | `presentation/feature/intervention/InterventionScreen.kt` | Shared full-screen calm Compose UI rendered identically in system overlay and Activity. |
| Presentation | `presentation/feature/intervention/InterventionViewModel.kt` | Loads intervention content, observes theme mode, and refreshes quotes cleanly. |
| Presentation | `presentation/feature/intervention/InterventionActivity.kt` | Isolated edge-to-edge full-screen Activity (`excludeFromRecents="true"`, `singleTask`, Back intercepted). |
| Platform | `protection/intervention/OverlayLifecycleOwner.kt` | `LifecycleOwner` + `SavedStateRegistryOwner` + `ViewModelStoreOwner` for WindowManager Compose views. |
| Platform | `protection/intervention/InterventionOverlayManager.kt` | Full-screen `TYPE_APPLICATION_OVERLAY` Compose overlay manager with leak-free teardown. |
| Platform | `protection/intervention/SessionInterruptionController.kt` | Coordinates Accessibility session interruption + device/Coach Home intents. |
| Platform | `protection/intervention/InterventionCoordinator.kt` | Connects `LocalInterventionBus` to session interruption, overlay manager, and fallback Activity. |
| Accessibility | `protection/accessibility/CoachAccessibilityService.kt` | Adds safe `WeakReference`-backed `interruptBrowsingSession()` and `performHomeAction()` helpers. |
