# Digital Discipline Coach — Streak System Design

## 1. Product Definition & Invariants

Per `docs/master_prompt.md`, the Streak System rewards daily consistency with calm, positive reinforcement:

- **Tracked metrics**:
  - **Current streak** (`currentStreakDays`)
  - **Longest streak** (`longestStreakDays`)
  - **Last relapse date** (`lastRelapseDate`)
  - Supporting anchor fields: `streakStartDate`, `lastEvaluatedDate`, `updatedAtEpochMillis`
- **Core rule**: A streak day is a device-local calendar day without disabling protection.
- **Non-relapse rule for blocked attempts**: Detected or blocked adult-content attempts (`DetectedContentEvent`) **never** reset the user's streak and **never** record a relapse unless the user also disables protection.
- **Durability & privacy**: All streak statistics persist locally in Room SQLite (`streak_state` singleton row), survive app restarts, and never leave the device.

---

## 2. Architecture

| Layer | Component | Responsibility |
| --- | --- | --- |
| Domain Model | `StreakData` | Pure Kotlin snapshot (`currentStreakDays`, `longestStreakDays`, `streakStartDate`, `lastEvaluatedDate`, `lastRelapseDate`, `updatedAtEpochMillis`). |
| Domain Engine | `StreakCalculator` | Pure, deterministic daily calculation and relapse-recording state machine. |
| Domain Use Cases | `EvaluateDailyStreakUseCase` | Reconciles persisted `StreakData` against `ClockProvider.today()` and local `ProtectionRepository.observeDisableHistory()`, saving updates atomically. |
| Domain Use Cases | `ObserveStreakUseCase` | Reactive `Flow<StreakData>` stream backed by `StreakRepository`. |
| Domain Use Cases | `RecordStreakRelapseUseCase` | Explicitly resets `currentStreakDays` to `0`, records `lastRelapseDate`, and monotonically preserves `longestStreakDays` (invoked only when Prompt 07's 3-screen disable flow completes). |
| Data / Persistence | `StreakRepositoryImpl` + `StreakDao` (`streak_state`) | Stores the singleton row (`id = 1`) in Room SQLite with non-negative and monotonic invariants. |
| Background Work | `DailyStreakWorker` (`@HiltWorker`) + `WorkScheduler` | Scheduled via `DigitalDisciplineApplication.onCreate()` (using lazy `Provider<WorkScheduler>` so `HiltWorkerFactory` initializes safely first) as unique periodic work (`WorkNames.DAILY_STREAK_EVALUATION`, 24-hour interval, `ExistingPeriodicWorkPolicy.KEEP`). |
| Presentation | `HomeViewModel` + `HomeScreen` | Displays live **Current Streak**, **Longest Streak**, **Steady since** start date, and **Last reset** date; re-evaluates immediately on UI resume (`LifecycleResumeEffect` → `refreshOnResume()`). |

---

## 3. Daily Streak Calculation Algorithm (`StreakCalculator`)

Given persisted `existing: StreakData`, device-local `today: LocalDate`, `nowEpochMillis: Long`, and local `disableDates: Set<LocalDate>`:

1. **Resolve latest relapse date**:
   - Compute `latestDisableOnOrBeforeToday = disableDates.filterNot { it.isAfter(today) }.maxOrNull()`.
   - Compute `latestRelapse = max(existing.lastRelapseDate, latestDisableOnOrBeforeToday)`.
2. **Guard against backward clock shifts**:
   - If `today < existing.lastEvaluatedDate` and no newer disable event occurred (e.g., timezone travel), return `existing` unchanged so streaks are never decremented or corrupted.
3. **Disable occurred today (`latestRelapse == today`)**:
   - Set `currentStreakDays = 0`, `streakStartDate = null`, `lastRelapseDate = today`, `lastEvaluatedDate = today`.
   - Preserve `longestStreakDays = max(existing.longestStreakDays, existing.currentStreakDays, 0)`.
4. **Clean calendar day (`latestRelapse != today`)**:
   - Determine `effectiveStartDate`:
     - Keep `existing.streakStartDate` if present, `<= today`, and strictly after `latestRelapse`.
     - Otherwise, if `latestRelapse != null`, start on `latestRelapse.plusDays(1)`.
     - Otherwise (first-time clean start), start on `today`.
   - Compute `currentStreakDays = ChronoUnit.DAYS.between(effectiveStartDate, today) + 1` (minimum `1`).
   - Compute `longestStreakDays = max(existing.longestStreakDays, existing.currentStreakDays, currentStreakDays)`.
5. **Idempotency**:
   - Repeated evaluations on the same day return the exact same state without double-counting or unnecessary database writes.

### Edge Case Matrix

| Scenario | Resulting `currentStreakDays` | Resulting `longestStreakDays` | Resulting `lastRelapseDate` |
| --- | ---: | ---: | --- |
| Brand-new user on Day 1 (no disable) | `1` | `1` | `null` |
| Repeated evaluations on same day | Unchanged | Unchanged | Unchanged |
| App unopened for 5 clean days | Advances by `+5` | Updates if new high | Unchanged |
| Detected/blocked website attempt (protection stays on) | Unchanged | Unchanged | Unchanged |
| Protection disabled today (after 10-day streak) | `0` | `10` (preserved) | `today` |
| Next clean calendar day after disable | `1` | `10` (preserved) | Previous relapse date |
| Disable recorded 3 days ago before next evaluation | `3` | `max(prev, 3)` | Date of disable |
| Device clock moves backward (timezone shift) | Unchanged | Unchanged | Unchanged |

---

## 4. Home Screen Presentation

On the **Home** screen under **Consistency**:
- Two balanced metric cards show **Current Streak** and **Longest Streak** with proper singular/plural labels (`1 day` vs `2 days`).
- A calm details card shows **Steady since** (`streakStartDate` or `"Ready for a fresh day"`) and **Last reset** (`lastRelapseDate` or `"None recorded"`).
- Supportive helper copy reinforces the product rule without guilt or fear: *"Every calendar day without disabling protection counts forward. Blocked attempts never reset your streak."*
