---
name: handoff-game-dev
description: >-
  Workflow runbook for developing, extending, testing, and releasing the Handoff
  offline Android party game app. Use when adding a new game module, expanding
  curated offline word/prompt banks, adding sound/haptic feedback, rendering
  Compose previews, or preparing a signed release build and v* GitHub Release.
---

# Handoff Development & Release Runbook

Use these procedures when extending or releasing **Handoff** (`com.handoff.app`).

## 1. Adding a New Pass-and-Play Game

Follow the existing self-contained package pattern (`sayathing`, `contact`, `impostor`, `blindtime`, `forehead`, `spectrum`):

1. **Accent & Route:**
   - Add a distinct high-contrast accent (`>= 4.5:1` against `#111113`) in `core/theme/Color.kt` and add it to `ThemeContrastTest.kt`.
   - Add a `@Serializable data object <GameName> : HandoffRoute` entry in `navigation/HandoffRoute.kt`.
2. **Pure Rules Engine (`<game>/<Game>Engine.kt`):**
   - Implement all rules, no-repeat queues, shufflers, scoring, and locale-safe formatting with **zero `android.*` imports**.
   - Avoid IEEE-754 `-0.0` traps in `atan2` math and avoid `String.format` with default locale.
3. **Split-State ViewModel (`<game>/<Game>UiState.kt`, `<game>/<Game>ViewModel.kt`):**
   - Put discrete screen phases/config in `StateFlow<*UiState>`.
   - Put 60–120fps timers, progress bars, alphas, or angles in `MutableLongState` / `MutableFloatState` exposed directly on the `ViewModel`.
   - Inject `SoundPlayer`, `HapticPlayer`, `MonotonicClock`, and `WordRepository` via constructor (no DI annotations).
4. **Compose Screen & Previews (`<game>/<Game>Screen.kt`):**
   - Split stateful `<Game>Screen(viewModel, ...)` from stateless `<Game>Content(...)` so `@Preview` functions render cleanly without Android singletons.
   - Read high-frequency state **only** inside tiny leaf composables or draw-phase lambdas (`Canvas`, `Modifier.drawBehind`, `Modifier.graphicsLayer`).
   - Use `computedStateOf` for fast threshold booleans, `FrameTickerEffect` for frame loops, `KeepScreenOnEffect` during active rounds, and `Modifier.onPointerDown` / `Modifier.onHoldGesture` for reflex/peek inputs.
   - Add `@Preview` functions for Setup, Active, and End/Reveal states.
5. **Wiring:**
   - Register the `entry<HandoffRoute.<GameName>>` in `MainActivity.kt` using `handoffViewModelFactory { ... }`.
   - Add the tile to `HomeHubScreen.kt`.
6. **Tests:**
   - Add `<game>/<Game>EngineTest.kt` under `app/src/test/kotlin/com/handoff/app/`.

## 2. Expanding Offline Content Banks

Content banks live under `core/data/banks/`:
- `RapidFireBank.kt` — Built-in categories (`CLASSIC` & `UNIQUE`, used by Say a Thing and Blind Time Bomb).
- `ImpostorBank.kt` — `WordPack`s (`>= 25` distinct words per pack).
- `ForeheadBank.kt` — `WordPack`s (`>= 30` distinct prompts per pack).
- `SpectrumBank.kt` — `SpectrumPair`s (`leftLabel` ↔ `rightLabel`, `CLASSIC` & `UNIQUE`).

After editing any bank, run `.\gradlew.bat testDebugUnitTest --tests "*.WordRepositoryTest"` to verify zero duplicate IDs, zero duplicate entries within packs, non-blank strings, and minimum pool counts.

## 3. Audio & Haptic Feedback

- Sound clips live in `app/src/main/res/raw/sfx_*.wav` (16-bit 44.1kHz mono PCM) and are preloaded into `SoundPool` inside `core/audio/AudioEngine.kt`.
- Whenever adding a new `SoundEffect` enum entry:
  1. Add the `.wav` clip in `app/src/main/res/raw/`.
  2. Preload it in `AudioEngine.init`.
  3. Add its matching waveform branch in `core/audio/PcmSynthesizer.kt` so the `AudioTrack` fallback remains exhaustive.
- Pair gameplay transitions with `HapticPattern` in `core/audio/HapticEngine.kt` (both engines honor the DataStore mute toggle automatically).

## 4. Verification Checklist

Run all checks before committing:

```powershell
# 1. Lint, JVM unit tests, debug APK, and R8-minified release APK
.\gradlew.bat lint testDebugUnitTest assembleDebug assembleRelease

# 2. Turkish-locale verification (guards against locale-sensitive casing/decimal bugs)
$env:JAVA_TOOL_OPTIONS="-Duser.language=tr -Duser.country=TR"
.\gradlew.bat testDebugUnitTest --rerun-tasks --no-configuration-cache
Remove-Item Env:JAVA_TOOL_OPTIONS -ErrorAction SilentlyContinue
```

If UI changed, render updated previews through the **Android Compose Preview** sidecar (`gradle://.?:app@debug`) and inspect the output PNGs for typography, contrast, and bounds before updating `docs/screenshots/`.

## 5. Cutting a Signed GitHub Release

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Verify `.\gradlew.bat lint testDebugUnitTest assembleRelease` passes locally and confirm the signature via `apksigner verify --print-certs app\build\outputs\apk\release\app-release.apk`.
3. Commit and push to `main` and confirm `.github/workflows/ci.yml` passes green.
4. Tag and push a semantic version tag matching `v*`:
   ```powershell
   git tag -a v1.0.1 -m "Handoff v1.0.1"
   git push origin v1.0.1
   ```
5. `.github/workflows/release.yml` automatically runs `lint` + `testDebugUnitTest`, decodes `ANDROID_KEYSTORE_BASE64` into `$RUNNER_TEMP`, builds and verifies `Handoff-v1.0.1.apk`, publishes the GitHub Release, and deletes the temporary keystore.
