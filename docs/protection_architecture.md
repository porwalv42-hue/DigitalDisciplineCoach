# Digital Discipline Coach — Protection & Device Admin Architecture

## 1. Overview

Digital Discipline Coach builds its protection architecture exclusively on **official, non-root Android 12–16 (API 31–36) mechanisms** designed to create calm, intentional friction while respecting user privacy and platform transparency.

All protection state, capability flags, and disable audit logs remain strictly on-device (`protection_state` Room table + `digital_discipline_preferences` DataStore mirror).

---

## 2. Architecture Components

| Layer | Component | Responsibility |
| --- | --- | --- |
| Domain Models | `ProtectionStatus`, `ProtectionPermissionState`, `ProtectionDashboardState`, `SafeguardReadiness` | Pure Kotlin representations of persisted protection mode, live OS safeguard permissions (5 checks), and derived readiness (`INACTIVE`, `SETUP_REQUIRED`, `PARTIALLY_ACTIVE`, `FULLY_PROTECTED`). |
| Domain Evaluator | `ProtectionReadinessEvaluator` | Deterministic state evaluator classifying current safeguard posture. |
| Domain Contract | `ProtectionSystemInspector` | Abstraction isolating domain use cases from Android `DevicePolicyManager`, `Settings`, `PowerManager`, and `Context`. |
| Domain Use Cases | `ObserveProtectionStatusUseCase`, `EnableProtectionUseCase`, `SyncProtectionCapabilitiesUseCase` | Reactive status observation, local protection enablement (Room + DataStore), and live OS permission synchronization. |
| Android Device Admin | `CoachDeviceAdminReceiver` + `res/xml/device_admin_policies.xml` | Minimal Device Admin receiver (`<uses-policies />` empty — zero destructive wipe/lock permissions) providing uninstall-friction accountability and a calm `onDisableRequested` reminder. |
| Android Accessibility | `CoachAccessibilityService` + `AccessibilityEventListener` + `res/xml/accessibility_service_config.xml` | Local-only Accessibility Service foundation exposing reactive `isServiceConnected` state and a thread-safe `CopyOnWriteArraySet<AccessibilityEventListener>` extension point for browser/URL detection and uninstall tamper shielding. |
| Strict Uninstall Shield | `domain/protection/tamper/TamperGuardModels.kt`, `TamperGuardPolicy.kt`, `SetStrictUninstallShieldUseCase.kt`, `protection/tamper/AccessibilityTamperGuard.kt` | Non-root Accessibility Settings & Uninstall Shield that guards Package Installer uninstall dialogs, Device Admin deactivation, App Info / Force Stop / Clear Data, Accessibility toggle-off, and System Date & Time outside the Wednesday `10:00–16:00` disable window while allowing initial safeguard setup (Overlay, Battery, Notifications, initial Device Admin activation) and standing down automatically during the allowed window. |
| Android Permissions | `AndroidProtectionPermissionManager`, `ProtectionSystemIntents`, `ProtectionModule` | Inspects all 5 Android safeguards safely on API 31–36 and launches system configuration screens wrapped in `runCatching` against OEM activity variations. |
| Boot Persistence | `ProtectionBootReceiver` | Local non-exported `BroadcastReceiver` (`ACTION_BOOT_COMPLETED`, `ACTION_MY_PACKAGE_REPLACED`) re-verifying scheduled WorkManager tasks via lazy `Provider<WorkScheduler>`. |
| Presentation | `ProtectionViewModel`, `ProtectionScreen`, `AppDestination.Protection` | Full **Protection Status Dashboard** reachable from both **Home** and **Settings**, auto-refreshing all 5 permission states on every `LifecycleResumeEffect`. |

---

## 3. Safeguards & Permission Management Matrix

| Safeguard | Android Mechanism | Runtime Check | User Setup Action | Role in Protection |
| --- | --- | --- | --- | --- |
| **Uninstall Safeguard** | `DeviceAdminReceiver` (`BIND_DEVICE_ADMIN`) | `DevicePolicyManager.isAdminActive(...)` | `DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN` | Adds an extra deliberate confirmation step before uninstalling the app. |
| **Browser Monitoring Service** | `AccessibilityService` (`BIND_ACCESSIBILITY_SERVICE`) | `CoachAccessibilityService.isServiceConnected` + `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` | `Settings.ACTION_ACCESSIBILITY_SETTINGS` | Enables local, on-device browser/window inspection (extended in Prompt 08). |
| **Display Over Other Apps** | `SYSTEM_ALERT_WINDOW` | `Settings.canDrawOverlays(context)` | `Settings.ACTION_MANAGE_OVERLAY_PERMISSION` | Improves reliability of launching the full-screen intervention experience (Prompt 09) from background detection events. |
| **Safeguard Notifications** | `POST_NOTIFICATIONS` (API 33+) | `ContextCompat.checkSelfPermission(...)` (auto-true on API 31–32) | `ActivityResultContracts.RequestPermission()` with fallback to `ACTION_APP_NOTIFICATION_SETTINGS` | Supports local protection notices on Android 13–16 without telemetry. |
| **Unrestricted Battery** | Doze / App Standby Exemption | `PowerManager.isIgnoringBatteryOptimizations(pkg)` | `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` | Reduces aggressive OEM background killing of local safeguards. |

---

## 4. Protection Enablement vs. Intentional Disabling

- **Enabling Protection (Prompt 06)**: Users can activate protection immediately from the Protection Status Dashboard via `EnableProtectionUseCase`, persisting `isProtectionEnabled = true` in both Room (`protection_state`) and Preferences DataStore (`protection_enabled`).
- **Disabling Protection (Prompt 07)**: Once enabled, **no unrestricted disable toggle** is exposed in Prompt 06. Disabling protection will be enforced strictly through Prompt 07's Wednesday `10:00` (inclusive) – `16:00` (exclusive) local-time window and 3-screen motivational confirmation flow.

---

## 5. Documented Android Platform Limitations

Because Digital Discipline Coach operates cleanly **without root access or Device Owner (MDM) provisioning**, Android enforces important user-sovereignty boundaries by design:

1. **Device Admin is friction, not an unbreakable lock**:
   - Standard (non-Device-Owner) Device Admin prevents direct one-tap uninstallation from the launcher, but Android always allows the device owner to visit *System Settings → Security → Device Admin Apps*, deactivate the admin, and then uninstall.
   - Calling `lockNow()` or attempting to trap users inside settings violates modern Android/Play policies and creates poor UX; Digital Discipline Coach intentionally requests an empty `<uses-policies />` set and relies on calm motivational accountability instead of coercion.
2. **Android 13–16 Restricted Settings for sideloaded APKs**:
   - On Android 13+ (API 33+), when an APK is sideloaded outside an official session-based app store installer, Android disables the Accessibility toggle by default until the user opens *App Info → ⋮ → Allow restricted settings*.
3. **Accessibility Service revocations & OEM battery managers**:
   - Aggressive OEM battery savers (e.g., Xiaomi MIUI/HyperOS, Samsung One UI Deep Sleeping Apps, OnePlus/OPPO/Vivo) may stop background Accessibility Services or delay WorkManager jobs unless the user grants unrestricted battery usage.
   - Android periodically reminds users of active Accessibility Services and permits manual revocation at any time.
4. **Safe Mode, ADB, and Factory Reset**:
   - Booting into Android Safe Mode temporarily disables third-party Accessibility Services.
   - Users with USB Debugging (`adb shell dpm remove-active-admin` / `adb uninstall`) or device factory reset retain full OS ownership.
5. **Background Activity Launch (BAL) restrictions on Android 12–16**:
   - Starting full-screen Activities from background services is tightly restricted on API 31–36; granting `SYSTEM_ALERT_WINDOW` (Display Over Other Apps) alongside an active Accessibility Service is required so Prompt 09's full-screen calm intervention can launch reliably.
6. **Distribution & Play Store Policy**:
   - Google Play requires prominent in-app disclosure and explicit review justification for `AccessibilityService` usage (core user-facing parental/self-control blocking purpose) and strictly restricts `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (which is why this app opens the standard `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` list instead of declaring the restricted direct-request permission).
7. **Privacy guarantee**:
   - Even with `canRetrieveWindowContent="true"` declared for Prompt 08's browser URL monitoring, `AndroidManifest.xml` declares **no `INTERNET` permission** and **no cloud backup**, providing an architectural guarantee that inspected foreground content cannot be exfiltrated off the device.
