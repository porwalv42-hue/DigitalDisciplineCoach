# Digital Discipline Coach — Deployment & Release Guide

## 1. Release Baseline & Environment Requirements

| Requirement | Version / Configuration |
| --- | --- |
| **Application ID** | `com.digitaldiscipline.coach` (`com.digitaldiscipline.coach.debug` for debug builds) |
| **Minimum SDK** | Android 12 (`API 31`) |
| **Target / Compile SDK** | Android 16 (`API 36`) |
| **Java / JDK Toolchain** | JDK 17 (LTS) |
| **Gradle Wrapper** | `8.14.3` (`./gradlew`) |
| **Android Gradle Plugin (AGP)** | `8.13.2` |
| **Kotlin / KSP2** | `2.3.21` / `2.3.12` |
| **Compose BOM / Material 3** | `2026.06.01` (`material3 1.4.0`) |
| **Hilt / Room / DataStore / WorkManager** | `2.58` / `2.8.5` / `1.2.1` / `2.11.2` |
| **Network Permissions** | None (`android.permission.INTERNET` is intentionally absent) |
| **Cloud Backup / Device Transfer** | Disabled (`android:allowBackup="false"`, API 31+ `data_extraction_rules.xml`) |

---

## 2. Local Build & Verification Commands

Run the full pre-release verification suite from the repository root:

```bash
# 1. Compile Debug APK and verify Room KSP schema export
./gradlew :app:assembleDebug

# 2. Execute all JVM unit & end-to-end domain integration tests
./gradlew :app:testDebugUnitTest

# 3. Run Android Lint static analysis
./gradlew :app:lintDebug

# 4. Run instrumented Room & application bootstrap tests (connected Android 12–16 device/emulator)
./gradlew :app:connectedDebugAndroidTest

# 5. Build minified Release APK & App Bundle (AAB) with R8 & resource shrinking
./gradlew :app:assembleRelease :app:bundleRelease
```

### Room Exported Schema Verification

On the first Gradle build with KSP2, the Room Gradle plugin generates:

```text
app/schemas/com.digitaldiscipline.coach.data.local.db.DigitalDisciplineDatabase/1.json
```

- Commit schema JSON files to Git whenever `DatabaseConfig.INITIAL_SCHEMA_VERSION` increments.
- Never re-add `fallbackToDestructiveMigration()` in `DatabaseModule.kt`; always supply an explicit `Migration(from, to)` so user streaks, protection status, and disable history survive app upgrades.

---

## 3. Release Signing Configuration

Never commit release keystores or passwords to Git (`.gitignore` excludes `*.jks`, `*.keystore`, and `local.properties`).

### Step 1: Generate an Upload / Release Keystore (one-time)

```bash
keytool -genkeypair -v \
  -keystore digital-discipline-coach-release.jks \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -alias coach-release
```

### Step 2: Configure Environment Variables or `local.properties`

Supply signing secrets outside version control (CI secrets or local `~/.gradle/gradle.properties`):

```properties
DDC_RELEASE_STORE_FILE=/secure/path/digital-discipline-coach-release.jks
DDC_RELEASE_STORE_PASSWORD=***
DDC_RELEASE_KEY_ALIAS=coach-release
DDC_RELEASE_KEY_PASSWORD=***
```

Add a `signingConfigs { create("release") { ... } }` block in `app/build.gradle.kts` referencing those Gradle properties before uploading signed AABs or distributing release APKs.

### Step 3: Verify Minified Release R8 Integrity

`app/build.gradle.kts` enables `isMinifyEnabled = true` and `isShrinkResources = true` for `release`, backed by `app/proguard-rules.pro`. Before shipping a release build, install the signed release APK on a physical Android 12–16 device and verify:

1. Cold start loads persisted theme preference without flicker (`UserPreferencesDataSource` enum decoding).
2. All 100 quotes load from `res/raw/quotes_catalog.json` and seed into Room (`CoachTypeConverters` + `QuoteCategory`).
3. All 1,250 blocked domains load from `res/raw/domain_blacklist.json` (`BlacklistConfigParser`).
4. `DailyStreakWorker` schedules cleanly via `HiltWorkerFactory` without `NoSuchMethodException`.
5. `CoachDeviceAdminReceiver`, `CoachAccessibilityService`, `CoachVpnService`, `ProtectionBootReceiver`, and `InterventionActivity` all activate cleanly without `ClassNotFoundException`.
6. Retain `app/build/outputs/mapping/release/mapping.txt` alongside each release version for local stack-trace deobfuscation.

---

## 4. Direct APK Installation Guide (Android 13–16 Restricted Settings)

Because Android 13+ (API 33–36) restricts `AccessibilityService` for sideloaded APKs by default, follow this exact onboarding sequence after installing a direct APK:

1. **Install APK** via USB (`adb install -r app-release.apk`) or on-device installer.
2. **Allow Restricted Settings (Android 13–16 sideloaded APKs)**:
   - Open **Android Settings → Apps → Digital Discipline Coach**.
   - Tap the top-right **⋮ (overflow menu)** → **Allow restricted settings** (authenticate with PIN/biometric).
   - *(Note: Apps installed through a session-based app store do not require this step.)*
3. **Configure Safeguards inside Protection Dashboard**:
   - Open **Digital Discipline Coach → Protection Dashboard**.
   - Activate **Uninstall Safeguard (Device Admin)** first.
   - Enable **Browser Monitoring Service (Accessibility)** under *Settings → Accessibility → Downloaded apps → Digital Discipline Coach*.
   - Grant **Display Over Other Apps (`SYSTEM_ALERT_WINDOW`)** so full-screen interventions appear reliably over Chrome/Firefox/etc. on Android 15–16.
   - Grant **Safeguard Notifications** (Android 13+) and set **Battery** to **Unrestricted**.
   - Confirm **Strict Uninstall Shield** is switched **ON** (enabled by default).
   - Tap **Enable Protection**.
4. **Optional Local DNS Inspection Foundation**:
   - Open **Settings → Content Detection → Local VPN DNS Foundation** to grant local `VpnService` consent if desired.

---

## 5. OEM Battery & Background Survival Notes

Aggressive OEM process killers can terminate Accessibility Services or delay WorkManager jobs unless exempted:

- **Google Pixel / Stock Android**: *App Info → App battery usage → Unrestricted*.
- **Samsung One UI**: *App Info → Battery → Unrestricted* AND *Settings → Device care → Battery → Background usage limits → Never auto sleeping apps → Add Digital Discipline Coach*.
- **Xiaomi MIUI / HyperOS**: *App Info → Autostart (ON)*, *Battery saver → No restrictions*, and lock the app card in Recents if desired.
- **OPPO / OnePlus / Realme (ColorOS / OxygenOS)**: *App Info → Battery usage → Allow background activity + Allow auto-launch*.
- **Vivo / iQOO (FuntouchOS / OriginOS)**: *App Info → Battery → High background power consumption (ON)* and *Autostart (ON)*.

---

## 6. Distribution & Policy Considerations (Direct APK vs. Google Play)

| Capability | Direct APK / Personal Deployment | Google Play Store Distribution |
| --- | --- | --- |
| **Local-Only Privacy (Zero `INTERNET`)** | Ready | Ready — strong Data Safety declaration ("No data collected or shared") |
| **`AccessibilityService` (Browser Monitoring)** | Ready (allow restricted settings on API 33+) | Requires prominent in-app disclosure + Play Console Accessibility API declaration justifying adult-content self-control blocking |
| **Strict Uninstall Shield (Blocking Settings)** | Ready — enabled by default | Google Play strictly scrutinizes Accessibility blocking of Android System Settings; review Play policy or default Strict Shield to opt-in if targeting public Play distribution |
| **Device Admin (`<uses-policies />` empty)** | Ready | Ready — zero destructive wipe/lock policies requested |
| **`SYSTEM_ALERT_WINDOW`** | Ready | Permitted when user-initiated for core blocking overlay functionality |
| **Battery Optimization** | Ready | Ready — uses standard `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` list without declaring Play-restricted `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` |

---

## 7. Updating Curated Local Catalogs

- **Motivational Quotes (`app/src/main/res/raw/quotes_catalog.json`)**:
  - Maintain calm, shame-free tone across all 5 categories (`DISCIPLINE`, `HEALTH`, `MENTAL_PEACE`, `RELATIONSHIPS`, `SELF_RESPECT`).
  - Keep `QuoteCatalogParserTest` and `ProductionHardeningIntegrationTest` passing after edits.
- **Blocked Domains (`app/src/main/res/raw/domain_blacklist.json`)**:
  - Store lowercase apex domains without `www.` (subdomains match automatically via `DomainBlacklistMatcher.findMatchingRule`).
  - Keep synthetic QA domains (`adult-test.invalid`, `blocked-demo.invalid`) and health/reference `allowlisted_domains` intact.
  - Increment the JSON `"version"` field and re-run `DomainBlacklistMatcherTest` + `ProductionHardeningIntegrationTest`.
- **Disable Window Schedule (`domain/protection/disablewindow/DisableWindowSchedule.kt` & `di/DisableWindowModule.kt`)**:
  - Default schedule is **Wednesday, `10:00` inclusive – `16:00` exclusive** (device-local clock).
  - Customize in a single DI binding (`DisableWindowModule`) and verify with `DisableWindowEvaluatorTest`.
