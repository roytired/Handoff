# AGENTS.md — Handoff Project Rules

Project-wide rules and architectural constraints for **Handoff**, an offline-first Android pass-and-play party game suite (`com.handoff.app`).

## 1. Stack & Dependency Boundaries
- **Module & Toolchain:** Single `:app` module under `app/src/main/kotlin/com/handoff/app/`. Kotlin `2.3.20`, AGP `9.5.3`, Gradle `9.9.4`, `compileSdk 37.1`, `minSdk 26`, Compose BOM `2026.11.01` (Compose `1.13`, Material 3 `1.5.0`), Navigation 3 `1.2.2`, `lifecycle-viewmodel-navigation3:2.11.1`, Preferences DataStore `1.3.0`.
- **Zero Heavy Dependencies:** Do **not** add Hilt, Dagger, Koin, Room, Retrofit, WorkManager, or `material-icons-extended`.
  - Wire dependencies manually through `AppContainer` (`HandoffApp.container`) and `handoffViewModelFactory { ... }`.
  - Add new icons as minimalist geometric `ImageVector`s in `core/ui/HandoffIcons.kt`.
- **Strictly Offline:** Never add `android.permission.INTERNET` or network calls to the app. Only `android.permission.VIBRATE` is permitted in `AndroidManifest.xml`.

## 2. Architecture & Performance Rules (60–120fps)
- **Pure Kotlin Rules Engines:** Keep all game rules, queues, shufflers, timers, angle math, and formatting in plain Kotlin (`*Engine.kt`) with **zero `android.*` imports** so JVM unit tests run fast and reliably.
- **Split-State Rule:**
  - Keep discrete UI state (`phase`, `activePlayer`, `score`, `currentCategory`) in `StateFlow<*UiState>`.
  - Isolate frame-rate values (countdown/elapsed ms, progress bars, dial needle angle, clock alpha, radar pulse) in primitive `MutableLongState` / `MutableFloatState` read **only** inside tiny leaf composables or draw-phase lambdas (`Canvas`, `Modifier.drawBehind`, `Modifier.graphicsLayer`).
  - Use Compose 1.13's `remember { computedStateOf { ... } }` for lightweight threshold booleans driven by fast-changing states (e.g., `< 10.0s` urgency, `>= 2.0s` hidden clock).
  - Drive all live clocks via `FrameTickerEffect` (`withFrameNanos` anchored to `MonotonicClock.elapsedRealtimeMs()` deltas).
- **Zero-Latency Reflex Input:** Register reflex taps (**Say a Thing**, **Blind Time**) on pointer-down via `Modifier.onPointerDown` (`awaitFirstDown`). Use `Modifier.onHoldGesture` for hold-to-peek interactions (**Contact**, **Impostor**).
- **Navigation 3 Guardrails:**
  - Destinations live in `navigation/HandoffRoute.kt` (`@Serializable sealed interface HandoffRoute : NavKey`), kept under R8 via `app/proguard-rules.pro`.
  - Keep `rememberSaveableStateHolderNavEntryDecorator()` and `rememberViewModelStoreNavEntryDecorator()` in `NavDisplay`.
  - Guard pushes (`backStack.lastOrNull() == HandoffRoute.HomeHub`) and pops (`backStack.lastOrNull() == expected && backStack.size > 1`) against rapid multi-tap bugs.
- **Screen Awake & Orientation:**
  - Use `KeepScreenOnEffect(enabled)` during active gameplay rounds.
  - Portrait is locked globally in `MainActivity`; only **Forehead** active gameplay switches via `LandscapeOrientationEffect(activeLandscape)` (`SCREEN_ORIENTATION_SENSOR_LANDSCAPE`, restoring `PORTRAIT` on dispose).

## 3. Minimalist Dark Hardware Design System
- **Palette (`core/theme/Color.kt`):** Background `#111113`, Surface `#1C1C20`, Hairline Border `#2C2C32`, Primary Text `#F4F3EE`, Muted `#9A9A9F`, Alert `#EF4444`, Got It `#34D399`, Pass `#F59E0B`. Use `#111113` (`HandoffColors.OnAccent`) for text on filled accent buttons.
- **Game Accents:** Say a Thing `#FF5C3A`, Contact `#C6F135`, Impostor `#9D7BFF`, Blind Time `#FF55A5`, Forehead `#E2E8F0`, Spectrum `#22D3EE`.
- **Typography (`core/theme/Type.kt`):** Bundled **Space Grotesk** for display/UI (`-0.02em` heading tracking) and **JetBrains Mono** with `fontFeatureSettings = "tnum"` for all timers, deltas, scores, badges, and Contact letters.
- **Layout & Accessibility:** `20.dp` outer screen padding, `1.dp` hairline borders instead of drop shadows, `heightIn(min = 52.dp)` on primary actions, edge-to-edge system bar padding, and WCAG AA contrast verified by `ThemeContrastTest`.

## 4. Locale Safety, Signing & Security
- **Locale-Safe Formatting:** Never rely on `String.format(...)` or default-locale `uppercase()`/`lowercase()` in engine code; use explicit ASCII/pure-Kotlin logic so non-US locales (tested under `tr_TR`) never alter decimal separators or letter casing.
- **Secrets Never Committed:** Never read, echo, stage, or commit `keystore.properties`, `local.properties`, `*.jks`, `*.keystore`, or `.apk` artifacts. Release signing loads `keystore.properties` locally and falls back to `ANDROID_KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` in CI.

## 5. Verification Bar
Before finishing any code change, run:
1. `.\gradlew.bat lint testDebugUnitTest assembleDebug` (plus `assembleRelease` when touching ProGuard, signing, Gradle, or navigation keys).
2. Turkish-locale unit test rerun when touching formatting, parsing, or casing logic:
   `$env:JAVA_TOOL_OPTIONS="-Duser.language=tr -Duser.country=TR"; .\gradlew.bat testDebugUnitTest --rerun-tasks --no-configuration-cache`
3. Keep Compose `@Preview`s compiling and visually verified after UI changes.
