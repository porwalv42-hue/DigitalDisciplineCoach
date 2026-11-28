# Digital Discipline Coach — Production Testing & QA Checklist

Use this checklist before cutting any release APK/AAB to verify every subsystem across unit tests, instrumented tests, and physical Android 12–16 (API 31–36) devices.

---

## 1. Automated Verification Commands

- [ ] `./gradlew :app:assembleDebug` succeeds cleanly with zero KSP/Hilt/Room compilation warnings or errors.
- [ ] `./gradlew :app:testDebugUnitTest` passes all **38 JVM unit & integration test suites** (`0` failures, `0` skipped).
- [ ] `./gradlew :app:lintDebug` completes with zero fatal/error issues.
- [ ] `./gradlew :app:connectedDebugAndroidTest` passes on an Android 12–16 device/emulator (`ApplicationBootstrapInstrumentedTest`, `DigitalDisciplineDatabaseTest`).
- [ ] `./gradlew :app:assembleRelease` produces a minified, resource-shrunk release APK with zero R8 warnings or missing-class regressions.

---

## 2. Architecture & Privacy Invariants

- [ ] **Clean Architecture purity**: Zero `android.*`, `androidx.*`, Room, DataStore, `protection.*`, or `dagger.*` imports inside `app/src/main/java/com/digitaldiscipline/coach/domain/`.
- [ ] **Zero network exfiltration**: `AndroidManifest.xml` does NOT declare `android.permission.INTERNET` or `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
- [ ] **No cloud backup or device transfer**: `android:allowBackup="false"`, `backup_rules.xml`, and `data_extraction_rules.xml` exclude all app files, databases, and DataStore preferences.
- [ ] **Sanitized event storage**: Attempting `https://www.adult-test.invalid/path/secret?token=123` stores ONLY `adult-test.invalid` in Room (`detected_content_events`), never raw URLs or query parameters.
- [ ] **Tone audit**: Zero shame, guilt, punitive, or fear-based wording across all 100 quotes, intervention overlays, disable screens, and protection prompts.

---

## 3. Navigation, Splash & Theme

- [ ] **Cold start**: Android 12+ Splash Screen holds smoothly until DataStore theme preference loads (no Light-to-Dark flash on dark-mode startup), then transitions once into Home.
- [ ] **One-way Splash pop**: Pressing hardware Back from Home exits the app cleanly and never returns to Splash.
- [ ] **Bottom navigation**: Switching between **Home** and **Settings** preserves scroll/filter state and highlights active icons cleanly.
- [ ] **Theme switching**: Switching **System / Light / Dark** in Settings updates surfaces, mountain artwork, status bar icons, and navigation bar contrast immediately and persists across process kill + restart.
- [ ] **Sub-screen navigation**:
  - Home → Protection Dashboard → Back returns cleanly to Home.
  - Settings → Protection Dashboard → Back returns to Settings.
  - Settings → Content Detection → Back returns to Settings.
  - Protection Dashboard (inside Wednesday window) → Disable Flow → Continue Protection pops cleanly back to Protection Dashboard.

---

## 4. Persistence (Room + Preferences DataStore)

- [ ] Quotes (100 bundled entries), Streak data, Protection status, Disable history, Strict Uninstall Shield flag, and Theme preference all survive force-close and device reboot.
- [ ] Non-destructive migration check: `DatabaseModule` omits `fallbackToDestructiveMigration()` and `app/schemas/.../1.json` exports cleanly on Gradle build.
- [ ] Clearing local detection log from Content Detection screen empties `detected_content_events` without affecting streaks, quotes, or protection status.

---

## 5. Motivational Quote Engine (~100 Quotes)

- [ ] `quotes_catalog.json` seeds 100 unique quotes on first launch (20 per category across `Discipline`, `Health`, `Mental Peace`, `Relationships`, `Self Respect`).
- [ ] Tapping **New reflection** cycles through quotes without repeating the immediately displayed quote.
- [ ] Category `FilterChip` selection filters both the active reflection card and **Browse library** modal bottom sheet accurately.
- [ ] Selecting a quote from the **Browse library** sheet updates the Home reflection card immediately.

---

## 6. Streak System & Background WorkManager

- [ ] Opening the app on Day 1 initializes **Current Streak = 1 day** and **Longest Streak = 1 day**.
- [ ] Advancing to the next calendar day without disabling protection increments **Current Streak** and **Longest Streak** automatically on app resume (`LifecycleResumeEffect`) and via periodic `DailyStreakWorker`.
- [ ] Triggering adult-content detection or Strict Uninstall Shield **NEVER** resets **Current Streak** or records a relapse date.
- [ ] Completing all 3 steps of the disable flow inside the Wednesday window resets **Current Streak** to `0`, records `lastRelapseDate`, and preserves **Longest Streak**.
- [ ] Rebooting the device triggers `ProtectionBootReceiver` and preserves unique periodic WorkManager schedule (`ddc_daily_streak_evaluation`).

---

## 7. Protection Dashboard, Safeguards & Strict Uninstall Shield

- [ ] Protection Dashboard accurately reports live status for all 5 safeguards:
  1. Device Admin (`CoachDeviceAdminReceiver`, empty `<uses-policies />`)
  2. Browser & Shield Accessibility Service (`CoachAccessibilityService`)
  3. Display Over Other Apps (`SYSTEM_ALERT_WINDOW`)
  4. Safeguard Notifications (`POST_NOTIFICATIONS` on API 33+, auto-granted on API 31–32)
  5. Unrestricted Battery Operation (`PowerManager.isIgnoringBatteryOptimizations`)
- [ ] Returning from any Android system settings screen refreshes all 5 readiness indicators automatically on `LifecycleResumeEffect`.
- [ ] **Strict Uninstall Shield — Setup Safety**:
  - While Protection is ON and Strict Shield is ON (outside Wednesday window), tapping **Activate Device Admin** (first-time setup), **Display Over Other Apps**, **Notifications**, or **Battery** is **NOT** blocked.
- [ ] **Strict Uninstall Shield — Active Blocking (outside Wednesday 10:00–16:00, Protection ON, Accessibility ON)**:
  - Attempting to **Uninstall** Digital Discipline Coach (launcher or Package Installer) immediately navigates to Home and opens the calm **Uninstall Shield** intervention overlay.
  - Attempting to **Deactivate Device Admin** for Digital Discipline Coach is immediately intercepted.
  - Opening **App Info** for Digital Discipline Coach (*Force Stop / Uninstall / Clear Storage*) is immediately intercepted.
  - Opening Digital Discipline Coach's **Accessibility toggle** to disable it is immediately intercepted.
  - Opening **System Date & Time** settings to change the clock is immediately intercepted.
  - Uninstalling an unrelated third-party app works normally (no false positive).
  - Turning the **Strict Uninstall Shield** switch OFF inside the app is locked while Protection is active outside Wednesday `10:00–16:00`.
- [ ] **Strict Uninstall Shield — Automatic Stand-Down**:
  - During Wednesday `10:00–16:00` local time, OR when Protection Mode is paused, the shield stands down cleanly and the Strict Shield switch unlocks.

---

## 8. Wednesday Disable Window & 3-Screen Motivational Flow

- [ ] **Boundary checks (device-local time zone)**:
  - Tuesday 23:59 → **Disable Protection** button is **hidden**.
  - Wednesday 09:59 → **Disable Protection** button is **hidden**.
  - Wednesday 10:00 (inclusive) → **Disable Protection** button appears on resume.
  - Wednesday 15:59 → **Disable Protection** button is visible.
  - Wednesday 16:00 (exclusive) → **Disable Protection** button is **hidden** again on resume.
- [ ] **3-Screen Disable Journey**:
  - Screen 1 displays Quote 1, **Continue Protection**, and **Disable Anyway** (does NOT disable yet).
  - Screen 2 displays distinct Quote 2, **Continue Protection**, and **Disable Anyway** (does NOT disable yet).
  - Screen 3 displays distinct Quote 3, live streak context, **Continue Protection**, and **Final Disable**.
  - Tapping **Continue Protection** on Screen 1, 2, or 3 cancels immediately leaving protection ON and streak untouched.
  - If the clock crosses `16:00` mid-flow before **Final Disable**, Screen 3 blocks disabling and displays the calm *Disable window has closed* view.
  - Tapping **Final Disable** on Screen 3 inside the window disables protection across Room + DataStore, writes a `DisableHistoryRecord`, and resets current streak while preserving longest streak.

---

## 9. Adult Content Detection Layer

- [ ] `domain_blacklist.json` (`v2.0.0`) loads **1,250 blocked domains**, **10 allowlisted domains**, and **29 URL keywords** cleanly in < 10 ms.
- [ ] Navigating in Chrome (or Firefox / Edge / Brave / Samsung Internet / DuckDuckGo) to `https://adult-test.invalid` (or any blocked domain/subdomain) triggers detection immediately when Protection + Accessibility are enabled.
- [ ] Navigating to allowlisted reference/health domains (`wikipedia.org`, `nih.gov`, `mayoclinic.org`, `who.int`, `cdc.gov`) NEVER triggers false positives, even on pages containing words like `pornography`.
- [ ] Rapid repeated events on the same domain are deduplicated cleanly by the 5-second cooldown window.
- [ ] Content Detection screen shows live detector status, browser coverage count, blacklist counts, sanitized recent detection list, and **Local VPN DNS Foundation** start/stop toggle (gracefully handling VPN consent cancellation or revocation).
- [ ] When Protection Mode is paused, content detection stays on standby and does not show interventions.

---

## 10. Full-Screen Calm Intervention Experience

- [ ] **Preview**: Tapping **Preview Calm Intervention** on the Content Detection screen opens the full-screen nature-inspired UI (animated breathing sunrise halo, alpine mountains, random motivational quote, intact streak message, 3 healthy habits, **Another reflection**, **Return to Home Screen**, **Open Digital Discipline Coach**).
- [ ] **Live Overlay (`SYSTEM_ALERT_WINDOW` granted)**: Detecting adult content interrupts the browser immediately and renders a true full-screen `TYPE_APPLICATION_OVERLAY` window over the browser on Android 12–16 (including Android 15/16 BAL enforcement).
- [ ] **Fallback Activity (`SYSTEM_ALERT_WINDOW` denied)**: Gracefully falls back to isolated `InterventionActivity` (`excludeFromRecents="true"`, `singleTask`).
- [ ] **Session Interruption & Back Key**:
  - Pressing hardware/gesture **Back** on either the overlay or `InterventionActivity` does **NOT** drop back into the blocked webpage; it interrupts the session and returns to the device Home screen.
  - Tapping **Return to Home Screen** dismisses cleanly to the device launcher.
  - Tapping **Open Digital Discipline Coach** dismisses cleanly and opens the app's Home screen.
  - Tapping **Another reflection** swaps to a fresh non-repeating quote smoothly without closing the intervention.

---

## 11. Physical Device Compatibility Matrix

| Device Tier | Android Version | Key Checks |
| --- | --- | --- |
| Minimum SDK Baseline | Android 12 (`API 31`) | Splash screen, Room/DataStore, `TYPE_APPLICATION_OVERLAY`, auto-granted notifications, Device Admin + Accessibility |
| Restricted Settings Tier | Android 13 / 14 (`API 33–34`) | Sideloaded APK *Allow restricted settings*, `POST_NOTIFICATIONS` runtime prompt, edge-to-edge bars |
| Modern BAL Tier | Android 15 / 16 (`API 35–36`) | Full-screen `TYPE_APPLICATION_OVERLAY` delivery over browsers without BAL rejection, edge-to-edge cutout/insets rendering |
| OEM Coverage | Pixel, Samsung One UI, Xiaomi MIUI/HyperOS, OnePlus/OPPO, Vivo | Strict Uninstall Shield package recognition (`Settings` & `PackageInstaller` variants), Unrestricted Battery survival |
