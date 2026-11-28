# Architecture — Digital Discipline Coach

## 1. Architectural Vision

Digital Discipline Coach is a local-first, privacy-preserving native Android application designed to help users reduce or eliminate adult-content consumption through website blocking, friction-based protection controls, calm motivational interventions, and habit reinforcement.

The architecture follows **Clean Architecture** combined with **MVVM + Unidirectional Data Flow (UDF)** in Jetpack Compose:

- Strict separation of concerns between UI (`presentation`), business rules (`domain`), local persistence (`data`), Android system integrations (`platform`), background execution (`worker`), and wiring (`di`).
- Zero backend, zero analytics, and zero cloud synchronization in the initial architecture — all state, preferences, quotes, streak metrics, and future detection logs stay strictly on-device.
- Test-first abstractions for time (`ClockProvider`), coroutines (`DispatcherProvider`), and background scheduling (`WorkScheduler`) so critical rules (such as the Wednesday `10:00`–`16:00` local-time disable window and daily streak evaluation) are deterministically unit-testable.

---

## 2. SDK & Platform Baseline

SDK version selections are enforced in `app/build.gradle.kts` and recorded here alongside `docs/current_status.md`:

| Setting | Value | Android Release | Architectural Rationale |
|---------|-------|-----------------|-------------------------|
| `minSdk` | **31** | Android 12 | Guarantees native `java.time.*` APIs without core library desugaring, modern `DataExtractionRules`, SplashScreen platform support, adaptive icons, and modern Android security/privacy behavior. |
| `targetSdk` | **36** | Android 16 | Aligns with current Google Play and platform behavior requirements, including mandatory edge-to-edge layout handling (`enableEdgeToEdge()`), foreground service type declarations, and Android 16 runtime semantics. |
| `compileSdk` | **36** | Android 16 | Matches `targetSdk = 36` so all Android 16 framework APIs and compatible AndroidX libraries compile cleanly without unsupported API warnings. |
| JVM Target | **17** | Java 17 bytecode | Required by AGP 8.13.x and compatible with Android Studio JBR 21 / JDK 17+. Configured via Kotlin 2.3 typed `compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }`. |

---

## 3. Build Toolchain & Dependency Matrix

All versions are centralized in `gradle/libs.versions.toml` and selected as a mutually compatible set verified for `compileSdk = 36` and AGP 8.x:

| Layer / Tool | Artifact / Plugin | Version | Notes |
|--------------|-------------------|---------|-------|
| Gradle Wrapper | `gradle-8.14.3-bin.zip` | `8.14.3` | Meets AGP 8.13.x floor (`>= 8.13`) and Kotlin 2.3.21 supported range (`7.6.3–9.3.0`). |
| Android Gradle Plugin | `com.android.application` | `8.13.2` | Officially supports `compileSdk = 36`, bundles R8 `>= 8.13.19` for Kotlin 2.3, and remains compatible with Hilt 2.58. |
| Kotlin & Compose Compiler | `org.jetbrains.kotlin.android`, `org.jetbrains.kotlin.plugin.compose` | `2.3.21` | First-party Compose Compiler Gradle plugin; compatible with Hilt 2.58 metadata reader. |
| Symbol Processing | `com.google.devtools.ksp` | `2.3.12` | KSP2 used exclusively for Hilt, AndroidX Hilt, and Room (zero `kapt`). |
| Dependency Injection | `com.google.dagger:hilt-android` + `hilt-android-compiler` | `2.58` | Compile-time DI graph with KSP2 support. |
| AndroidX Hilt Extensions | `androidx.hilt:hilt-lifecycle-viewmodel-compose`, `hilt-navigation-compose`, `hilt-work`, `hilt-compiler` | `1.3.0` | Provides modern `androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel()`, Navigation Compose integration, and `HiltWorkerFactory` (`minCompileSdk <= 36`). |
| Jetpack Compose | `androidx.compose:compose-bom` | `2026.06.01` | Manages Compose UI, Graphics, Material 3, Tooling, and Compose UI Test versions compatible with `compileSdk = 36`. |
| AndroidX Core & Lifecycle | `core-ktx` (`1.18.0`), `activity-compose` (`1.13.0`), `lifecycle-*` (`2.10.0`), `navigation-compose` (`2.9.8`) | `compileSdk = 36` ceiling | Explicitly avoids AndroidX artifacts requiring `minCompileSdk = 37`. |
| Local Database | `androidx.room:*` + `androidx.room` Gradle plugin | `2.8.5` | KSP compiler + schema export configured at `app/schemas/` for migration verification. |
| Local Preferences | `androidx.datastore:datastore-preferences` | `1.2.1` | Coroutine-native, asynchronous replacement for `SharedPreferences`. |
| Background Tasks | `androidx.work:work-runtime-ktx` | `2.11.2` | On-demand initialization via `Configuration.Provider` + `HiltWorkerFactory`. |
| Coroutines | `kotlinx-coroutines-core`, `kotlinx-coroutines-android`, `kotlinx-coroutines-test` | `1.10.2` | Structured concurrency across repositories, use cases, workers, and ViewModels. |

---

## 4. Clean Architecture Layering

```text
+-------------------------------------------------------------------+
|                        Presentation Layer                         |
|  Jetpack Compose Screens • Navigation • Theme • @HiltViewModels   |
|  Observes StateFlow<UiState>, emits UiIntent / UiEvent            |
+----------------------------------+--------------------------------+
                                   | depends on
                                   v
+-------------------------------------------------------------------+
|                           Domain Layer                            |
|  Pure Kotlin Models • Repository Interfaces • Use Cases           |
|  Zero Android framework imports — deterministic JVM unit tests    |
+----------------------------------+--------------------------------+
                                   ^ implements
                                   |
+----------------------------------+--------------------------------+
|                            Data Layer                             |
|  Room Database & DAOs • Preferences DataStore • Mappers           |
|  Repository Implementations • Local Resource Loaders              |
+-------------------------------------------------------------------+

Cross-cutting Foundations:
  • core/      — AppResult, DispatcherProvider, ClockProvider (local time)
  • di/        — Hilt @Modules wiring interfaces to implementations
  • worker/    — WorkManager scheduler & @HiltWorker background tasks
  • platform/  — Android system services (Device Admin, Accessibility, VPN)
```

### Dependency Rules

1. **`domain`** has **no dependency** on Android framework classes (`android.*`), Jetpack Compose, Room, DataStore, or WorkManager.
2. **`presentation`** depends only on `domain` (models and use cases) and `core` abstractions; it never accesses Room DAOs, DataStore keys, or system services directly.
3. **`data`** implements `domain.repository` interfaces and isolates Room entities, DataStore preference keys, and resource loading behind mappers.
4. **`di`** is the sole composition root binding implementations (`data`, `core`, `worker`, `platform`) to interfaces (`domain`, `core`).
5. **`platform`** (added in Prompts 06, 08, 09) bridges Android OS hooks (`DeviceAdminReceiver`, `AccessibilityService`, `VpnService`, intervention launcher) into `domain` use cases via Hilt entry points without embedding business rules in framework callbacks.

---

## 5. Package Structure (`com.digitaldiscipline.coach`)

### Implemented in Prompt 01

```text
app/src/main/java/com/digitaldiscipline/coach/
├── DigitalDisciplineApplication.kt         # @HiltAndroidApp + Configuration.Provider (HiltWorkerFactory)
├── core/
│   ├── common/
│   │   ├── AppDispatchers.kt               # DispatcherProvider + Hilt coroutine qualifiers
│   │   └── AppResult.kt                    # Typed Success/Error wrapper preserving CancellationException
│   └── time/
│       └── ClockProvider.kt                # Device-local ZoneId/ZonedDateTime/LocalDate abstraction
├── domain/
│   ├── model/
│   │   └── AppBuildInfo.kt                 # Pure domain build/SDK metadata model
│   ├── repository/
│   │   └── AppInfoRepository.kt            # Domain contract for build/SDK metadata
│   └── usecase/
│       ├── UseCase.kt                      # Base Suspend/Flow UseCase contracts
│       └── GetAppBuildInfoUseCase.kt       # Vertical-slice use case for foundation verification
├── data/
│   ├── local/
│   │   ├── db/
│   │   │   └── DatabaseConfig.kt           # Room database name, schema version, @DatabaseName qualifier
│   │   └── preferences/
│   │       └── PreferencesConfig.kt        # Top-level Preferences DataStore singleton delegate
│   ├── mapper/
│   │   └── Mapper.kt                       # Functional Entity <-> Domain mapping contract
│   └── repository/
│       └── AppInfoRepositoryImpl.kt        # Android-backed AppInfoRepository implementation
├── di/
│   ├── CoroutineModule.kt                  # DispatcherProvider, qualifiers, @ApplicationScope
│   ├── DatabaseModule.kt                   # Room DI foundation (expanded with AppDatabase & DAOs in Prompt 03)
│   ├── DataStoreModule.kt                  # Singleton DataStore<Preferences> provider
│   ├── RepositoryModule.kt                 # @Binds domain repository interfaces to data implementations
│   ├── TimeModule.kt                       # @Binds SystemClockProvider -> ClockProvider
│   └── WorkManagerModule.kt                # WorkManager & WorkScheduler providers
├── worker/
│   └── WorkScheduler.kt                    # WorkNames constants + WorkScheduler abstraction
└── presentation/
    ├── MainActivity.kt                     # @AndroidEntryPoint + enableEdgeToEdge() Compose host
    ├── common/
    │   └── UiState.kt                      # UiState / UiIntent / UiEvent UDF markers
    └── feature/
        └── foundation/
            ├── FoundationViewModel.kt      # @HiltViewModel proving Hilt -> UseCase -> StateFlow pipeline
            └── FoundationScreen.kt         # Minimal foundation Compose screen + @Preview
```

### Planned Incremental Expansion (Prompts 02–10)

| Prompt | Planned Packages / Additions |
|--------|------------------------------|
| **02** | `presentation/theme/` (calm Light/Dark Material 3 palettes & typography), `presentation/navigation/` (NavHost & routes), `presentation/feature/{splash,home,settings}/` |
| **03** | `data/local/db/{entity,dao,converter,AppDatabase}`, `data/local/preferences/UserPreferencesDataSource`, persistence repositories & mappers, `app/schemas/1.json` |
| **04** | `res/raw/` categorized ~100 motivational quotes catalog, `domain/{model,usecase}/quote/`, `data/repository/QuoteRepositoryImpl` |
| **05** | `domain/{model,usecase}/streak/`, daily rollover calculation using `ClockProvider`, streak persistence & Home dashboard UI |
| **06** | `platform/admin/` (`DeviceAdminReceiver`), `platform/accessibility/` (AccessibilityService foundation), permission management & Protection status dashboard |
| **07** | `domain/usecase/protection/EvaluateDisableWindowUseCase` (Wednesday `10:00` inclusive – `16:00` exclusive local clock), 3-step motivational disable Compose flow |
| **08** | `domain/detection/` (modular URL analyzer, blacklist matcher, future AI classifier interface), `platform/accessibility/` browser monitor, `platform/vpn/` VPN architecture |
| **09** | `presentation/feature/intervention/` full-screen nature-inspired blocking overlay activity/screen + return-to-home interruption |
| **10** | Full integration audit, release ProGuard/R8 validation, deployment guide, testing checklist |

---

## 6. Key Infrastructure Decisions

### 6.1 Local-First Privacy & Security Posture

- `android:allowBackup="false"` is set in `AndroidManifest.xml`.
- Explicit exclusion rules in `res/xml/data_extraction_rules.xml` (API 31+) and `res/xml/backup_rules.xml` block both cloud backup and device-to-device transfer for `root`, `file`, `database`, `sharedpref`, and `external` domains.
- No `INTERNET` permission is declared in the foundation phase; no analytics, crash-reporting, or cloud-sync SDKs are included.

### 6.2 WorkManager On-Demand Initialization with Hilt

- `DigitalDisciplineApplication` implements `androidx.work.Configuration.Provider` and injects `HiltWorkerFactory`.
- `AndroidManifest.xml` removes **only** `androidx.work.WorkManagerInitializer` inside `androidx.startup.InitializationProvider` using `tools:node="merge"` on the provider and `tools:node="remove"` on the metadata element, keeping other AndroidX App Startup initializers intact.
- `WorkManagerModule` exposes `WorkManager` and `WorkScheduler` as singletons so future `@HiltWorker` classes (daily streak validation, protection health verification) can be scheduled cleanly and tested via `work-testing`.

### 6.3 Room Schema Export & Future Migrations

- The `androidx.room` Gradle plugin (`2.8.5`) is configured with `room { schemaDirectory("$projectDir/schemas") }`, with `app/schemas/.gitkeep` committed so test asset tasks always resolve an existing directory.
- No empty `@Database` class is created in Prompt 01 (Room requires at least one entity per `@Database`); Prompt 03 will define the initial `@Database` version 1 schema and export `app/schemas/.../1.json`.

### 6.4 Device-Local Clock Abstraction

- `ClockProvider` wraps `ZoneId.systemDefault()` and `ZonedDateTime.now(zoneId())`.
- Every feature that depends on local calendar days or time windows (streak days in Prompt 05; Wednesday `10:00`–`16:00` disable window in Prompt 07) will depend exclusively on `ClockProvider` so tests can simulate exact boundary timestamps (e.g., Wednesday `09:59:59`, `10:00:00`, `15:59:59`, `16:00:00`, timezone shifts, and midnight rollovers).

### 6.5 Modularization Strategy

The repository starts with a single `:app` Gradle module organized by strict Clean Architecture package boundaries to keep build configuration simple, fast, and free of premature cross-module Hilt/KSP boilerplate during sequential feature development. Because `domain` already enforces zero Android dependencies and `core` isolates shared contracts, extracting `:core`, `:domain`, and `:data` into separate Gradle modules later requires moving packages without changing layer contracts.

---

## 7. Testing Architecture

- **JVM Unit Tests (`app/src/test/`)**: Fast, Android-free tests using JUnit 4 and `kotlinx-coroutines-test` for `core`, `domain` use cases, mappers, and ViewModels.
- **Database & Migration Tests (`app/src/test/` & `app/src/androidTest/`)**: Pre-configured with `androidx.room:room-testing` and exported schema JSONs in `app/schemas/`.
- **Background Work & UI Tests (`app/src/androidTest/`)**: Pre-configured with `androidx.work:work-testing`, `androidx.compose.ui:ui-test-junit4`, AndroidX JUnit, and Espresso.
