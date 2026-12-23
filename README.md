# Handoff

[![CI](https://github.com/roytired/Handoff/actions/workflows/ci.yml/badge.svg)](https://github.com/roytired/Handoff/actions/workflows/ci.yml)

**Handoff** is an offline-first Android pass-and-play party game suite built around a minimalist dark hardware aesthetic. Zero accounts, zero backend, zero internet permissions — just pick a game, tap, and pass the phone.

## Games

| Game | Accent | Format | How It Plays |
|---|---|---|---|
| **Say a Thing** | `#FF5C3A` | 1v1 Split-Screen | Chess-clock duel with 180°-rotated P2 half, pointer-down switching, `<10s` urgency tenths, Turn / 3-Turns / 12s Timed category swaps, and persisted `+ Custom` categories. |
| **Contact** | `#C6F135` | Group + Defender | Masked secret word host revealing only the active prefix (never leaking word length), hold-to-peek full word, and a built-in 5-second Contact countdown (`Blocked` / `Matched`). |
| **Impostor** | `#9D7BFF` | 3–12 Players | Pass-and-peek bluffing across 12 curated packs (336 words), dashed hold-to-peek role card, optional category hint, random starting speaker, and 3-minute discussion dial. |
| **Blind Time** | `#FF55A5` | 1–8 / Group | Dual-mode reflex game: **Blind Stop** fades the clock to `--.--` at 2.0s with pointer-down `STOP` & delta leaderboard; **Bomb** runs a hidden 15–45s escalating radar fuse. |
| **Forehead** | `#E2E8F0` | 2+ Players | Auto-switches to sensor-landscape charades across 12 packs (384 prompts) with gravity/accelerometer tilt hysteresis (`Got It` / `Pass`), invisible tap fallback zones, and round recap. |
| **Spectrum** | `#22D3EE` | 2 Teams / Group | Custom `Canvas` semicircular intuition dial across 88 opposing pairs with `atan2` drag, 5° haptic detents, concentric `4 / 3 / 2` point target bands, and animated shutter reveal. |

## Tech Stack

- **Language & Build:** Kotlin `2.3.20`, AGP `9.5.3`, Gradle `9.6.0`, `compileSdk 37.1`, `minSdk 26`, R8 full-mode minification & resource shrinking
- **UI & Navigation:** Jetpack Compose BOM `2026.11.01` (Compose `1.13`, Material 3 `1.5.0`), Navigation 3 (`1.2.2`, typed `@Serializable NavKey` + `NavDisplay`)
- **Architecture:** Zero-DI manual `AppContainer`, 60–120fps split-state (`StateFlow` + `MutableLongState`/`MutableFloatState` + `computedStateOf`), `withFrameNanos` anchored to `SystemClock.elapsedRealtime()`, pure-Kotlin rules engines
- **Persistence & Feedback:** Preferences DataStore (`1.3.0`), preloaded `SoundPool` WAV clips + PCM `AudioTrack` fallback, `VibrationEffect` haptics, bundled Space Grotesk & JetBrains Mono fonts

## Build & Test Commands

```powershell
# Run JVM unit tests across all pure rules engines, contrast, and content banks
.\gradlew.bat testDebugUnitTest

# Run Android Lint
.\gradlew.bat lint

# Build debug APK
.\gradlew.bat assembleDebug

# Build R8-minified release APK (signs automatically if keystore.properties or env vars are set)
.\gradlew.bat assembleRelease
```

## CI/CD & Automated Releases

- **CI (`.github/workflows/ci.yml`):** Runs Android Lint, JVM unit tests (default + `tr_TR` locale), and debug APK assembly on pushes/PRs to `main`, uploading the debug APK and reports as artifacts.
- **Releases (`.github/workflows/release.yml`):** Pushing a tag matching `v*` (e.g., `git tag v1.0.1 && git push origin v1.0.1`) runs lint + tests, decodes the release keystore into `$RUNNER_TEMP`, builds and verifies the signed R8 APK, and publishes `Handoff-<tag>.apk` as a GitHub Release.
  - Configure repository secrets: `ANDROID_KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
  - For local signed builds, place an untracked `keystore.properties` file (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) at the project root. Forks without signing credentials still build cleanly with `signingConfig = null`.
