# Digital Discipline Coach — Disable Window & 3-Step Motivational Flow

## 1. Overview & Specification Rules

Disabling protection is intentionally designed with calm, reflective friction:

- **Allowed Disable Window**:
  - **Day**: Wednesday (`DayOfWeek.WEDNESDAY`)
  - **Start**: `10:00` **inclusive** (`10:00:00.000` is open)
  - **End**: `16:00` **exclusive** (`15:59:59.999` is open; `16:00:00.000` is closed)
  - **Time Zone**: Device-local time zone via `ClockProvider.now()`
- **Outside the Window**:
  - The **Disable Protection** button is **completely hidden** (not rendered).
  - The UI re-evaluates the window on **every UI resume** (`LifecycleResumeEffect`), not only at initial launch.
- **Inside the Window (3-Screen Motivational Journey)**:
  - Screen 1: Distinct motivational quote + **Continue Protection** + **Disable Anyway**
  - Screen 2: Distinct motivational quote + **Continue Protection** + **Disable Anyway**
  - Screen 3: Distinct motivational quote + calm streak impact summary + **Continue Protection** + **Final Disable**
  - Protection is disabled **only** after all 3 steps complete **and** a final live-clock window check succeeds.

---

## 2. Separated Time-Condition Files (Easy Developer Configuration & Testing)

All disable-window time rules live in dedicated, pure-Kotlin files isolated from UI and persistence layers so developers can update schedules or test custom time conditions without modifying workflow code:

| File | Responsibility |
| --- | --- |
| `domain/protection/disablewindow/DisableWindowSchedule.kt` | Declarative schedule data class (`allowedDays`, `startTimeInclusive`, `endTimeExclusive`) and `DEFAULT_WEDNESDAY_WINDOW` constant (`WEDNESDAY`, `10:00` – `16:00`). |
| `domain/protection/disablewindow/DisableWindowStatus.kt` | Typed evaluation result (`isWithinAllowedWindow`, `evaluatedAt`, `schedule`, `nextWindowStart`, `currentWindowEnd`). |
| `domain/protection/disablewindow/DisableTimeCondition.kt` | Composable `DisableTimeCondition` functional interface plus standalone rules (`AllowedDayOfWeekCondition`, `LocalTimeRangeCondition`). |
| `domain/protection/disablewindow/DisableWindowEvaluator.kt` | Combines schedule conditions + optional `extraConditions`, evaluates against `ZonedDateTime`, and computes active end / upcoming start timestamps. |
| `di/DisableWindowModule.kt` | Single Hilt DI module providing `DisableWindowSchedule` and `DisableWindowEvaluator`. |

### How Developers Update or Test Time Conditions
1. **Change default schedule**: Edit `DisableWindowSchedule.DEFAULT_WEDNESDAY_WINDOW` in `DisableWindowSchedule.kt` (or return a custom `DisableWindowSchedule` from `DisableWindowModule.provideDisableWindowSchedule()`).
2. **Add custom predicates**: Pass additional `DisableTimeCondition` lambdas to `DisableWindowEvaluator(schedule, extraConditions)`.
3. **Unit test deterministically**: Pass any `ZonedDateTime` (and any `ZoneId`) directly to `DisableWindowEvaluator.evaluate(...)` — see `DisableWindowEvaluatorTest.kt`.

---

## 3. Lifecycle Re-Evaluation Policy

To ensure the disable button never remains stale across time boundaries:

| Screen | Re-Evaluation Hook | Behavior |
| --- | --- | --- |
| **Protection Dashboard** (`ProtectionScreen`) | `LifecycleResumeEffect` → `ProtectionViewModel.refreshCapabilities()` | Re-evaluates `EvaluateDisableWindowUseCase()` on every resume; reveals or hides the **Disable Protection** button immediately (`shouldShowDisableOption = isProtectionEnabled && isDisableWindowOpen`). |
| **Settings** (`SettingsScreen`) | `LifecycleResumeEffect` → `SettingsViewModel.refreshOnResume()` | Updates the live **Intentional Disable Window** status subtitle on every resume. |
| **Disable Flow** (`DisableFlowScreen`) | `LifecycleResumeEffect` → `DisableFlowViewModel.refreshWindowOnResume()` + re-check on every step tap + re-check inside `CompleteProtectionDisableUseCase` | Even if the clock crosses `16:00:00` while the user is on Screen 2 or Screen 3, the flow transitions cleanly to the calm **Window Closed** state and keeps protection active. |

---

## 4. End-to-End Flow & Persistence Side Effects

```text
Protection Dashboard (Protection Enabled + Wed 10:00–16:00)
        │  Tap "Disable Protection"
        ▼
Screen 1 (Quote #1) ──[Continue Protection]──▶ Return Protected
        │  [Disable Anyway] (window re-checked)
        ▼
Screen 2 (Quote #2) ──[Continue Protection]──▶ Return Protected
        │  [Disable Anyway] (window re-checked)
        ▼
Screen 3 (Quote #3 + Streak Note) ──[Continue Protection]──▶ Return Protected
        │  [Final Disable]
        ▼
CompleteProtectionDisableUseCase(completedMotivationalSteps = 3)
  1. Verifies steps >= 3 AND live clock still inside allowed window
  2. Writes DisableHistoryRecord to Room (`disable_history`)
  3. Sets `isProtectionEnabled = false` in Room (`protection_state`) + DataStore
  4. Calls RecordStreakRelapseUseCase() -> `currentStreakDays = 0`,
     `lastRelapseDate = today`, preserves `longestStreakDays`
        │
        ▼
Return to Protection Dashboard (Protection Paused)
```
