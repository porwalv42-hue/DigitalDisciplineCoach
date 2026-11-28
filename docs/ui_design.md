# UI Design System & Navigation — Digital Discipline Coach

## 1. Visual Design Philosophy

Digital Discipline Coach is built around a **calm, inspirational, modern, and premium** aesthetic inspired by **nature, mountain ridges at dawn, sunlight, and steady personal growth**.

### Tone of Voice & Emotional Guardrails

- **Always use**: Encouragement, calm clarity, self-respect, quiet confidence, and positive reinforcement (*"One steady day at a time"*, *"Choose clarity and calm today"*, *"Every steady day counts forward"*).
- **Never use**: Shame, guilt, alarmist red warnings, punitive counters, or fear-based language.
- **Visual calm**: Generous whitespace, soft organic rounded surfaces, muted natural greens and warm sunrise amber accents, and low-glare backgrounds (`#F6F8F5` in Light mode, `#0F1613` in Dark mode) rather than stark `#FFFFFF` / `#000000` contrast.

---

## 2. Color System — "Alpine Dawn & Quiet Forest"

Defined in `presentation/theme/Color.kt` and applied through `DigitalDisciplineCoachTheme` (`presentation/theme/Theme.kt`).

### 2.1 Light Theme (`LightColorScheme`)

| Role | Token | Hex | Usage |
|------|-------|-----|-------|
| `primary` | `AlpinePine` | `#1E5645` | Key labels, active indicators, section headers |
| `onPrimary` | `Color.White` | `#FFFFFF` | Text/icons on primary fills |
| `primaryContainer` | `MorningMoss` | `#CFEAE0` | Selected nav pill, selected theme chip |
| `onPrimaryContainer` | `AlpinePineDark` | `#072B20` | High-contrast content on `primaryContainer` |
| `secondary` | `MeadowSage` | `#4C6459` | Supporting accents and tonal controls |
| `secondaryContainer` | `MistySage` | `#D2E7DC` | Supporting icon badges and tonal cards |
| `tertiary` | `SunriseAmber` | `#96621C` | Sunlight highlights, streak milestones |
| `tertiaryContainer` | `GoldenDawn` | `#FCE2BE` | Reflection quote emblem & warm milestone badges |
| `background` / `surface` | `SunlitLimestone` | `#F6F8F5` | Low-glare sunlit canvas |
| `onBackground` / `onSurface` | `DeepSlateMoss` | `#161E1B` | Primary readable body & headings |
| `surfaceContainerLow` | `SurfaceLowLight` | `#EFF4F0` | Primary elevated cards and bottom navigation bar |
| `onSurfaceVariant` | `MutedCedar` | `#404D47` | Subtitles, metadata, secondary descriptions |
| `outlineVariant` | `WhisperMist` | `#C0CCC5` | Subtle hairlines inside grouped cards |
| `error` | `CalmTerracotta` | `#AD3D33` | Grounded, non-alarmist error tone |

### 2.2 Dark Theme (`DarkColorScheme`)

| Role | Token | Hex | Usage |
|------|-------|-----|-------|
| `primary` | `SoftEucalyptus` | `#8FD4BC` | Calm luminescent evergreen primary |
| `onPrimary` | `DeepCanopyOn` | `#03372A` | Text/icons on primary fills |
| `primaryContainer` | `DeepCanopy` | `#0F4C3C` | Selected nav pill, active chip container |
| `onPrimaryContainer` | `EucalyptusMist` | `#B7F1DC` | High-contrast content on `primaryContainer` |
| `secondary` | `MoonlitSage` | `#B3CCC0` | Supporting dark-mode accents |
| `secondaryContainer` | `PineShadow` | `#354C42` | Supporting dark icon containers |
| `tertiary` | `WarmHearthGold` | `#F0C27B` | Warm lantern sunlight accent |
| `tertiaryContainer` | `DuskAmber` | `#694408` | Warm dark-mode reflection highlights |
| `background` / `surface` | `DeepForestNight` | `#0F1613` | Restful forest-slate night canvas |
| `onBackground` / `onSurface` | `SoftMist` | `#E1E9E4` | Soft high-legibility foreground text |
| `surfaceContainerLow` | `SurfaceLowDark` | `#161F1B` | Grouped cards and bottom navigation bar |
| `onSurfaceVariant` | `SilverLichen` | `#BCCAC2` | Secondary copy and captions |
| `outlineVariant` | `NightOutlineVariant` | `#3D4B44` | Subtle card dividers |
| `error` | `SoftClay` | `#F2B8B0` | Gentle dark-mode error accent |

### 2.3 Extended Nature Tokens (`CoachExtendedColors`)

Accessed via `CoachTheme.extendedColors` (`CompositionLocal`):
- **Hero Dawn Gradient**: `heroGradientStart`, `heroGradientMiddle`, `heroGradientEnd` (`#1B4D3E` → `#4C8A70` light; `#112922` → `#245243` dark) with `onHero` / `onHeroMuted` text tokens.
- **Sunlight Accents**: `sunlightAccent`, `sunlightContainer`, `onSunlightContainer` for streak warmth and inspirational quote accents.
- **Calm Positive Status**: `calmSuccess`, `calmSuccessContainer`, `onCalmSuccessContainer` for active protection pills.
- **Layered Mountain Canvas**: `mountainFar`, `mountainMid`, `mountainNear` powering `MountainBackdrop`.

### 2.4 Theme Mode & Dynamic Color Policy

- Supports `ThemeMode.SYSTEM`, `ThemeMode.LIGHT`, and `ThemeMode.DARK` selectable directly from the Settings screen with immediate live switching and configuration-change survival (`rememberSaveable`, persisted via DataStore in Prompt 03).
- `dynamicColor` defaults to `false` to preserve the deliberate calm Alpine Dawn / Quiet Forest palette rather than unpredictable wallpaper colors.
- `MainActivity` reacts to the resolved Light/Dark state via `DisposableEffect(darkTheme)` and `enableEdgeToEdge(statusBarStyle, navigationBarStyle)` so status bar and navigation bar icons always remain legible.

---

## 3. Typography, Shapes & Spacing

### Typography (`presentation/theme/Type.kt`)
- **UI Scale (`CoachTypography`)**: Clean system `FontFamily.SansSerif` with generous line heights (`bodyLarge`: 16sp / 24sp; `headlineMedium`: 24sp / 32sp; `displayLarge`: 36sp / 44sp) — zero network font requests.
- **Editorial Quote Style (`CoachQuoteTextStyle`)**: `FontFamily.Serif`, `FontStyle.Italic`, `19.sp` with `29.sp` line height — gives daily reflections, Disable Flow screens (Prompt 07), and Intervention overlays (Prompt 09) an unhurried, reflective presence.

### Shapes (`presentation/theme/Shape.kt`)
- Soft organic rounded radii: `extraSmall = 8.dp`, `small = 12.dp`, `medium = 18.dp`, `large = 24.dp`, `extraLarge = 32.dp`.

### Spacing (`CoachTheme.spacing`)
- `xs = 4.dp`, `sm = 8.dp`, `md = 12.dp`, `lg = 16.dp`, `xl = 24.dp`, `xxl = 32.dp`, `screenHorizontal = 20.dp`.

---

## 4. Iconography & Custom Vector Artwork

- Following Material 3 `1.4.0` guidance (which dropped transitive `material-icons-core`), all app icons are crisp, lightweight 24dp Android Vector Drawables under `app/src/main/res/drawable/ic_*.xml`.
- `MountainBackdrop` (`presentation/components/MountainBackdrop.kt`) draws layered distant/mid/near mountain silhouettes and a warm multi-halo rising sun directly on Jetpack Compose `Canvas`, scaling smoothly with `Modifier.matchParentSize()` across font scales and screen sizes with zero bitmap memory footprint.

---

## 5. Navigation Architecture

Implemented in `presentation/navigation/AppDestination.kt` and `presentation/navigation/AppNavHost.kt`.

### Route Graph (Prompt 02)

```text
[Platform Android 12+ Splash (core-splashscreen)]
                       │
                       ▼
              AppDestination.Splash  (full-screen, no bottom bar)
                       │  popUpTo(Splash, inclusive = true)
                       ▼
              AppDestination.Home ◄──────► AppDestination.Settings
                 (Bottom Bar visible on top-level tabs only)
```

### Back-Stack & Chrome Rules

1. **Cold-start continuity**: `MainActivity` calls `installSplashScreen()` with `Theme.DigitalDisciplineCoach.Starting` (`#F6F8F5` light / `#0F1613` dark) so there is zero white flash before `SplashRoute` appears.
2. **One-way Splash exit**: Completing `SplashRoute` navigates to `Home` with `popUpTo(AppDestination.Splash.route) { inclusive = true }`, ensuring pressing Back from `Home` exits the app rather than returning to Splash.
3. **Top-level tab switching**: `navigateToTopLevel()` pops up to `AppDestination.Home.route` with `saveState = true`, `launchSingleTop = true`, and `restoreState = true` — preserving scroll position and preventing duplicate destinations on the back stack.
4. **Bottom bar visibility (`NavigationPolicy`)**: Visible strictly on `TopLevelDestination` routes (`Home`, `Settings`), and automatically hidden on `Splash` as well as future full-screen immersive routes (`DisableFlow` in Prompt 07 and `Intervention` in Prompt 09).
5. **Calm transitions**: Unhurried cross-fade (`320ms` enter / `220ms` exit) matching the peaceful visual tone.

### Reserved Extension Points for Upcoming Prompts

- **Prompt 06**: Protection setup & permissions dashboard routes launched from Home / Settings.
- **Prompt 07**: Nested 3-step `DisableFlow` graph (`step_1` → `step_2` → `step_3`) with bottom bar hidden.
- **Prompt 09**: Full-screen `Intervention` route/activity with nature backdrop and return-to-home interruption.

---

## 6. Screen Anatomy (Prompt 02)

### 6.1 Splash Screen (`presentation/feature/splash/`)
- Full-bleed edge-to-edge Alpine Dawn / Quiet Forest vertical gradient with `MountainBackdrop`.
- Circular translucent emblem badge hosting the mountain-and-sun launcher vector.
- Gentle `650ms` alpha fade-in for the app name, sunrise tagline (*"One steady day at a time"*), and calm pillar subtitle.
- Driven by `SplashViewModel` (`1300ms` calm cadence, ready for local DB/state warm-up hooks in Prompt 03).

### 6.2 Home Screen Skeleton (`presentation/feature/home/`)
- **Hero Mountain Banner**: Device-local time-aware greeting (*Good morning / afternoon / evening* via `ClockProvider`, refreshed on `LifecycleResumeEffect`), encouraging headline, layered `MountainBackdrop`, and calm protection readiness pill.
- **Daily Reflection Card**: Editorial-serif quote card preview with sunrise icon badge (wired to the 100-quote repository in Prompt 04).
- **Consistency Section**: Two side-by-side streak metric cards (`Current Streak`, `Longest Streak`) with `-- days` skeleton placeholders and positive helper copy (wired to streak persistence in Prompt 05).
- **Your Space Overview & Settings Entry**: Calm local-privacy & protection overview card plus a `FilledTonalButton` shortcut to Settings.

### 6.3 Settings Screen Skeleton (`presentation/feature/settings/`)
- Clean Material 3 `TopAppBar` with single-layer inset handling (`contentWindowInsets = WindowInsets(0, 0, 0, 0)` inside the outer shell).
- **Appearance**: Live `FilterChip` selector (`System`, `Light`, `Dark`) immediately updating the entire app theme and system bar contrast.
- **Protection & Guardrails**: Honest upcoming skeleton rows for Protection Controls (Prompt 06), Intentional Disable Window (*Wednesdays, 10:00 – 16:00 local time*, Prompt 07), and Content Detection (Prompt 08) without deceptive inactive toggles.
- **Privacy & Local Storage**: Clear on-device privacy statement (expanded with retention/reset controls in Prompt 03).
- **About**: Displays live version, build code, and `minSdk`/`targetSdk` compatibility from `GetAppBuildInfoUseCase`.

---

## 7. Accessibility & Edge-to-Edge Compliance

- Full Android 16 (`targetSdk = 36`) edge-to-edge layout compliance: `MainActivity` configures `enableEdgeToEdge`, Splash pads inner content via `safeDrawingPadding()`, Home applies `statusBarsPadding()`, Settings uses `TopAppBar` status-bar insets, and `CoachAppShell` applies bottom-bar padding once with zero double-insets.
- Every icon supplies localized `contentDescription` strings (`R.string.cd_*`).
- `MountainBackdrop` in the Home hero uses `Modifier.matchParentSize()` so large accessibility font scales never clip or expose unstyled margins.
- All primary/secondary/text color pairs target WCAG AA+ contrast across both Light and Dark themes.
