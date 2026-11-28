# Digital Discipline Coach — Data Model & Persistence Architecture

## 1. Overview & Privacy Guarantees

Digital Discipline Coach uses a **100% local-first persistence layer** combining:
1. **Room SQLite (`digital_discipline_coach.db`, schema v1)** for structured relational data:
   - Categorized motivational quotes (`quotes`)
   - Consistency streak statistics (`streak_state`)
   - Protection mode state & Android safeguard readiness (`protection_state`)
   - Disable workflow audit history (`disable_history`)
   - Privacy-minimized on-device detected-content intervention records (`detected_content_events`)
2. **Jetpack Preferences DataStore (`digital_discipline_preferences`)** for fast, atomic key-value user preferences:
   - Appearance preference (`SYSTEM` / `LIGHT` / `DARK`)
   - Fast-read protection status mirror & timestamps
   - Onboarding completion state
   - Bounded on-device detection-event retention period (days)

### Mandatory Privacy & On-Device Invariants
- **No cloud synchronization & no analytics**: The application declares no `INTERNET` permission, includes no analytics/telemetry SDKs, and never transmits data off-device.
- **No automatic Android cloud backup or device transfer**: `AndroidManifest.xml` enforces `android:allowBackup="false"` together with explicit API 31+ `data_extraction_rules.xml` and `backup_rules.xml` exclusion rules covering both Room databases and Preferences DataStore files.
- **Browsing URLs never persisted or exported**: `DetectedEventRepositoryImpl` defensively sanitizes every incoming domain/URL via `DomainSanitizer.extractHostOnly(...)` before writing to SQLite. Schemes, user credentials, ports, URL paths, query parameters, and fragments are stripped in memory so only a normalized lowercase hostname (e.g., `example.com`) is retained locally.
- **Streak integrity invariant**: Per `master_prompt.md`, rows written to `detected_content_events` represent blocked/intercepted attempts and **never** reset `streak_state.current_streak_days`. Only completing the disable protection workflow resets the current streak (while preserving `longest_streak_days`).

---

## 2. Clean Architecture Layering

```text
presentation (MainActivity / MainViewModel)
        │  depends on
        ▼
domain (Pure Kotlin — zero Android / Room / DataStore imports)
  ├── model/
  │     ├── QuoteCategory, Quote
  │     ├── StreakData
  │     ├── ProtectionStatus
  │     ├── DisableHistoryRecord
  │     ├── DetectionSource, DetectedContentEvent
  │     └── AppThemePreference, UserPreferences
  └── repository/
        ├── QuoteRepository
        ├── StreakRepository
        ├── ProtectionRepository
        ├── DetectedEventRepository
        └── UserPreferencesRepository
        ▲  implemented by
        │
data (Room 2.8.5 + Preferences DataStore 1.2.1 + Hilt DI)
  ├── local/db/
  │     ├── DatabaseConfig.kt
  │     ├── DigitalDisciplineDatabase.kt
  │     ├── converter/CoachTypeConverters.kt
  │     ├── entity/ (5 @Entity tables)
  │     └── dao/    (5 @Dao interfaces)
  ├── local/preferences/
  │     ├── PreferencesConfig.kt
  │     └── UserPreferencesDataSource.kt
  ├── local/privacy/DomainSanitizer.kt
  ├── mapper/PersistenceMappers.kt
  └── repository/ (5 *RepositoryImpl bindings)
```

---

## 3. Room Database Schema (`digital_discipline_coach.db`)

- **Database Class**: `com.digitaldiscipline.coach.data.local.db.DigitalDisciplineDatabase`
- **Schema Version**: `1` (`DatabaseConfig.INITIAL_SCHEMA_VERSION`)
- **Schema Export**: `exportSchema = true` → exported to `app/schemas/` by the Room Gradle plugin (`room { schemaDirectory("$projectDir/schemas") }`).
- **Type Converters** (`CoachTypeConverters`):
  - `LocalDate?` ↔ ISO-8601 `TEXT` (`yyyy-MM-dd`)
  - `DayOfWeek` ↔ `TEXT` (`MONDAY`..`SUNDAY`)
  - `QuoteCategory` ↔ `TEXT` (`DISCIPLINE`, `HEALTH`, `MENTAL_PEACE`, `RELATIONSHIPS`, `SELF_RESPECT`)
  - `DetectionSource` ↔ `TEXT` (`ACCESSIBILITY`, `VPN`, `BROWSER_MONITOR`, `AI_CLASSIFIER`)

### 3.1 Table: `quotes` (`QuoteEntity`)
Stores seeded (~100 quotes populated in Prompt 04) and optional user-custom motivational quotes.

| Column | SQLite Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `INTEGER` | Primary key, auto-generated |
| `text` | `TEXT` | NOT NULL, **UNIQUE index** (ensures idempotent seeding) |
| `author` | `TEXT` | Nullable |
| `category` | `TEXT` | NOT NULL, **indexed** (`QuoteCategory`) |
| `is_custom` | `INTEGER` | NOT NULL (`Boolean`, default `0`) |
| `last_shown_at_epoch_millis` | `INTEGER` | Nullable epoch millis for rotation/recency tracking |

**DAO (`QuoteDao`)**: `observeAll`, `observeByCategory`, `getCount`, `getRandomQuote`, `getRandomQuoteByCategory`, `insertAllIgnoreConflicts`, `upsertAll`, `markShown`, `deleteCustomQuotes`, `deleteAll`.

### 3.2 Table: `streak_state` (`StreakEntity`)
Singleton-row table (`id = 1`) holding durable streak statistics across app restarts.

| Column | SQLite Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `INTEGER` | Primary key, fixed `SINGLETON_ID = 1` |
| `current_streak_days` | `INTEGER` | NOT NULL (clamped `>= 0` in repository) |
| `longest_streak_days` | `INTEGER` | NOT NULL (monotonic `>= current_streak_days`, preserved across resets) |
| `streak_start_date` | `TEXT` | Nullable ISO `LocalDate` |
| `last_evaluated_date` | `TEXT` | Nullable ISO `LocalDate` (supports idempotent daily WorkManager evaluation in Prompt 05) |
| `last_relapse_date` | `TEXT` | Nullable ISO `LocalDate` |
| `updated_at_epoch_millis` | `INTEGER` | NOT NULL epoch millis |

**DAO (`StreakDao`)**: `observeStreak(id)`, `getStreak(id)`, `upsert`, `deleteAll`.

### 3.3 Table: `protection_state` (`ProtectionStateEntity`)
Singleton-row table (`id = 1`) storing the user's protection mode toggle and Android safeguard flags.

| Column | SQLite Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `INTEGER` | Primary key, fixed `SINGLETON_ID = 1` |
| `is_protection_enabled` | `INTEGER` | NOT NULL (`Boolean`, mirrored to Preferences DataStore) |
| `enabled_at_epoch_millis` | `INTEGER` | Nullable epoch millis of most recent enable action |
| `last_disabled_at_epoch_millis` | `INTEGER` | Nullable epoch millis of most recent disable action |
| `is_device_admin_active` | `INTEGER` | NOT NULL (`Boolean`, prepared for Prompt 06) |
| `is_accessibility_service_enabled` | `INTEGER` | NOT NULL (`Boolean`, prepared for Prompt 06/08) |
| `is_vpn_protection_enabled` | `INTEGER` | NOT NULL (`Boolean`, prepared for Prompt 08) |
| `updated_at_epoch_millis` | `INTEGER` | NOT NULL epoch millis |

**DAO (`ProtectionStateDao`)**: `observeProtectionState(id)`, `getProtectionState(id)`, `upsert`, `deleteAll`.

### 3.4 Table: `disable_history` (`DisableHistoryEntity`)
Append-only local audit log of completed protection-disable workflows.

| Column | SQLite Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `INTEGER` | Primary key, auto-generated |
| `disabled_at_epoch_millis` | `INTEGER` | NOT NULL, **indexed** (supports descending sort & cutoff pruning) |
| `disabled_local_date` | `TEXT` | NOT NULL, **indexed** (ISO `LocalDate` in device-local timezone) |
| `day_of_week` | `TEXT` | NOT NULL (`DayOfWeek`, e.g., `WEDNESDAY`) |
| `local_time_iso` | `TEXT` | NOT NULL (device-local time string, e.g., `14:15:00`) |
| `was_within_allowed_window` | `INTEGER` | NOT NULL (`Boolean`, Wednesday 10:00 inclusive – 16:00 exclusive) |
| `completed_motivational_steps` | `INTEGER` | NOT NULL (expected `3` after Prompt 07 disable flow) |
| `previous_streak_days` | `INTEGER` | NOT NULL (streak length immediately prior to disable) |

**DAO (`DisableHistoryDao`)**: `observeAllDescending`, `getCount`, `insert`, `deleteOlderThan`, `deleteAll`.

### 3.5 Table: `detected_content_events` (`DetectedContentEventEntity`)
Strictly on-device, privacy-minimized record of blocked/detected adult-content attempts.

| Column | SQLite Type | Constraints / Notes |
| --- | --- | --- |
| `id` | `INTEGER` | Primary key, auto-generated |
| `detected_at_epoch_millis` | `INTEGER` | NOT NULL, **indexed** |
| `detected_local_date` | `TEXT` | NOT NULL, **indexed** (ISO `LocalDate`) |
| `matched_domain` | `TEXT` | NOT NULL — **sanitized host-only string** produced by `DomainSanitizer.extractHostOnly(...)`; never a raw URL |
| `source` | `TEXT` | NOT NULL (`DetectionSource`) |
| `intervention_shown` | `INTEGER` | NOT NULL (`Boolean`) |

**DAO (`DetectedContentEventDao`)**: `observeRecent(limit)`, `getCount`, `insert`, `deleteOlderThan`, `deleteAll`.

---

## 4. Preferences DataStore Schema (`digital_discipline_preferences`)

Managed by `UserPreferencesDataSource` backed by the singleton `DataStore<Preferences>` provided in `DataStoreModule`.

| Preference Key | Type | Default | Validation / Behavior |
| --- | --- | --- | --- |
| `theme_preference` | `String` | `"SYSTEM"` | Parsed against `AppThemePreference`; invalid/unknown values safely fall back to `SYSTEM`. Wired to `MainViewModel` + `MainActivity` with `SharingStarted.Eagerly` so Light/Dark theme persists across restarts with zero cold-start flicker. |
| `protection_enabled` | `Boolean` | `false` | Mirrored automatically by `ProtectionRepositoryImpl.setProtectionEnabled(...)` for fast cold-start and service lookups. |
| `protection_enabled_at_millis` | `Long` | `null` | Set when protection transitions to enabled; preserved across subsequent disables. |
| `last_disabled_at_millis` | `Long` | `null` | Set when protection transitions to disabled. |
| `onboarding_completed` | `Boolean` | `false` | Tracks whether initial local onboarding / safeguard setup has completed. |
| `detection_retention_days` | `Int` | `30` | Clamped to `1..90` days (`UserPreferences.MIN_DETECTION_RETENTION_DAYS..MAX_DETECTION_RETENTION_DAYS`). |

### IO Error Recovery
`UserPreferencesDataSource.preferencesFlow` catches `IOException` and emits `emptyPreferences()`, rethrowing unexpected exceptions. This follows the official Jetpack DataStore resilience pattern and guarantees startup never crashes on storage read faults.

---

## 5. Retention & Deletion Policy (All Stored Data)

Every persisted dataset has an explicit retention rule, programmatic deletion path, and OS uninstall cleanup guarantee:

| Data Store / Table | Retention Behavior | Automated Pruning API | Explicit User / App Deletion API | Uninstall / Clear Data Behavior |
| --- | --- | --- | --- | --- |
| `quotes` (seeded catalog) | Retained locally while app is installed to keep offline quotes available. | None (static catalog ~100 quotes; unique index prevents unbounded growth). | `QuoteRepository.clearAllQuotes()` (re-seeded on next launch in Prompt 04). | Permanently removed by Android OS. |
| `quotes` (`is_custom = true`) | Retained locally until user deletes them. | None. | `QuoteRepository.deleteCustomQuotes()` or `clearAllQuotes()`. | Permanently removed by Android OS. |
| `streak_state` | Retained locally indefinitely while app is installed so streak history survives restarts. | Single fixed row (`id = 1`); constant storage footprint. | `StreakRepository.resetCurrentStreak(...)` (preserves `longestStreakDays`) or `StreakRepository.clearStreakData()` (full wipe). | Permanently removed by Android OS. |
| `protection_state` | Retained locally indefinitely while app is installed. | Single fixed row (`id = 1`); constant storage footprint. | Overwritten on toggle; cleared via full app data reset. | Permanently removed by Android OS. |
| `disable_history` | Retained locally for user self-reflection and discipline accountability; bounded optionally by caller cutoff. | `ProtectionRepository.pruneDisableHistoryOlderThan(cutoffEpochMillis)` (ready for scheduled WorkManager housekeeping). | `ProtectionRepository.clearDisableHistory()`. | Permanently removed by Android OS. |
| `detected_content_events` | **Short-lived, privacy-minimized local log**. Default retention window is **30 days** (`UserPreferences.detectionEventRetentionDays`, configurable within `1..90` days). Stores sanitized hostnames only. | `DetectedEventRepository.pruneEventsOlderThan(cutoffEpochMillis)` (scheduled via WorkManager in subsequent prompts using `detectionEventRetentionDays`). | `DetectedEventRepository.clearAllEvents()` for immediate one-action local wipe. | Permanently removed by Android OS. |
| `digital_discipline_preferences` | Retained locally while app is installed. | Fixed key set (6 keys); constant storage footprint. | `UserPreferencesRepository.clearAllPreferences()` resets all keys to defaults. | Permanently removed by Android OS. |

---

## 6. Migration & Reliability Policy

1. **No silent destructive migrations**: `DatabaseModule.provideDatabase(...)` intentionally does **not** attach `.fallbackToDestructiveMigration()`. Losing a user's long-running streak or protection state silently on an app upgrade is unacceptable.
2. **Versioned schema exports**: Every Room schema change increments the database version, checks the exported schema JSON under `app/schemas/` into version control, and adds an explicit `androidx.room.migration.Migration(from, to)` plus a `MigrationTestHelper` verification test.
3. **Coroutine threading discipline**: All Room repository suspend mutations execute on the injected `@IoDispatcher`, while `Flow` queries stream updates asynchronously without blocking the main thread.
