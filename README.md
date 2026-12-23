<p align="center">
  <img src="docs/logo.svg" width="92" height="92" alt="Handoff logo" />
</p>

<h1 align="center">Handoff</h1>

<p align="center">
  <a href="https://github.com/roytired/Handoff/actions/workflows/ci.yml"><img src="https://github.com/roytired/Handoff/actions/workflows/ci.yml/badge.svg" alt="CI" /></a>
  <a href="https://github.com/roytired/Handoff/releases/latest"><img src="https://img.shields.io/github/v/release/roytired/Handoff?color=FF5C3A" alt="Release" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-9A9A9F" alt="License: MIT" /></a>
</p>

<p align="center">
  Offline-first Android pass-and-play party game suite. Zero accounts, zero backend, zero internet permissions — pick a game, tap, and pass the phone.
</p>

<p align="center">
  <a href="https://github.com/roytired/Handoff/releases/latest"><strong>Download Latest APK</strong></a> <em>(Android 8.0+ / API 26)</em>
</p>

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/hub.png" width="210" alt="Home Hub" /><br /><sub><b>Home Hub</b></sub></td>
    <td align="center"><img src="docs/screenshots/say_a_thing.png" width="210" alt="Say a Thing" /><br /><sub><b>Say a Thing</b></sub></td>
    <td align="center"><img src="docs/screenshots/contact.png" width="210" alt="Contact" /><br /><sub><b>Contact</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/impostor.png" width="210" alt="Impostor" /><br /><sub><b>Impostor</b></sub></td>
    <td align="center"><img src="docs/screenshots/blind_time.png" width="210" alt="Blind Time" /><br /><sub><b>Blind Time</b></sub></td>
    <td align="center"><img src="docs/screenshots/spectrum.png" width="210" alt="Spectrum" /><br /><sub><b>Spectrum</b></sub></td>
  </tr>
</table>

<p align="center">
  <img src="docs/screenshots/forehead.png" width="520" alt="Forehead (Landscape)" /><br />
  <sub><b>Forehead</b> (auto sensor-landscape tilt charades)</sub>
</p>

## Games

- **Say a Thing** — 1v1 split-screen chess-clock duel with 180° P2 half, category switch modes, and custom categories.
- **Contact** — Secret-word host with prefix-only reveals, hold-to-peek full word, and a 5s Contact countdown.
- **Impostor** — 3–12 player hold-to-peek bluffing across 12 packs (336 words) with a 3-minute discussion dial.
- **Blind Time** — **Blind Stop** (clock fades to `--.--` at 2s) and **Bomb** (hidden 15–45s escalating radar fuse).
- **Forehead** — Landscape tilt charades across 12 packs (384 prompts) with gravity hysteresis and tap fallback zones.
- **Spectrum** — Semicircular intuition dial across 88 opposing pairs with 5° haptic detents and shutter reveal.

## Build

Built with Kotlin 2.3, Jetpack Compose (BOM `2026.11.01`, Material 3 `1.5.0`), Navigation 3, Preferences DataStore, AGP `9.5.3`, and Gradle `9.9.4`.

```bash
./gradlew testDebugUnitTest   # Pure JVM rules-engine & contrast tests
./gradlew lint                # Android Lint
./gradlew assembleDebug       # Debug APK
./gradlew assembleRelease     # R8-minified APK (signed if keystore.properties or CI env vars are set)
```

## License

[MIT](LICENSE)
