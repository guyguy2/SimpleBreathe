# Simple Breathe - AGENTS.md

## Project

- **App Name**: Simple Breathe
- **Package / Application ID**: `com.happypuppy.simplebreathe`
- **Module**: `:app` (single-module clean domain/data/feature split)
- **Stack**: Kotlin 2.x, Jetpack Compose + Material 3, Type-safe Navigation Compose, Koin, Room + KSP, DataStore Preferences, Media3 ExoPlayer/MediaSessionService, `kotlinx-serialization-json`
- **SDKs**: `minSdk = 24`, `compileSdk = 37.1`, `targetSdk = 36`
- **Plan Tracker**: Read and update [PLAN.md](PLAN.md) across sessions.

## Commands

Run from `/Users/guy/dev/android/simple_breathe`:

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

Emulator verification (always target an explicit `-s emulator-NNNN`, start parallel `Pixel_10` instances with `-read-only`, and never install debug builds on a physical phone):

```bash
adb -s emulator-5566 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5566 shell am start -n com.happypuppy.simplebreathe/.MainActivity
```

Never run bare `./gradlew connectedDebugAndroidTest` or bare `adb`.

## Agent Workflow & Tooling

- Follow workspace standards in `/Users/guy/dev/android/AGENTS.md`.
- Prefer local verification (`./gradlew`, `android` CLI, `Pixel_10` emulator) over GitHub Actions.
- Keep `PLAN.md` updated as milestones complete.

## Android & UX Best Practices

- Follow `android-ux-design` and `android-compose-ui`: custom calm Material 3 tonal surface tokens, `tnum` tabular figures for dynamic timers/counts, `>= 48.dp` touch targets, WCAG contrast, reduced-motion support, and externalized strings in `res/values/strings.xml`.
- Never use `delay(1000)` to decrement breathing timers; always drive session engines from `MonotonicClock`.
- Always release `AudioFocus`, stop `ExoPlayer` / `BreathingPlaybackService`, and clear `FLAG_KEEP_SCREEN_ON` on session stop, back navigation, or completion.
- Keep all assets 100% original/Play-safe. Do not copy copyrighted assets from reference bundles.

## Architecture

- `domain/`: pure Kotlin models, monotonic session engines (`BreathingSessionEngine`, `BreathHoldTestEngine`), and use cases (`CalculateStreakUseCase`, `AggregateProgressUseCase`). Zero Android framework dependencies.
- `data/`: Room database (`exercises`, `session_records`), DataStore preferences, repositories, and SAF JSON `BackupManager`.
- `core/`: `MonotonicClock`, audio (`AudioCuePlayer`, `AmbientSoundPlayer`, `AudioFocusManager`, `BreathingPlaybackService`), `HapticsController`, and Compose theme/components.
- `feature/`: Compose screens and ViewModels (`home`, `session`, `info`, `editor`, `progress`, `settings`, `navigation`).

## Testing

- Unit tests use JUnit 4, `kotlinx-coroutines-test`, and Turbine.
- Session engines are tested deterministically with a fake `MonotonicClock`.
- Streak calculations and Day/Week/Month/Year chart buckets are tested across midnight and timezone boundaries.

## Build, Versioning and Release

- Supports `-PversionCode` / `-PversionName` (or `VERSION_CODE` / `VERSION_NAME` env vars) with clean semantic defaults (`1` / `"1.0"`).
- Enforces `targetSdk >= 36` on release variants via `androidComponents`.
- Declares no `INTERNET` permission.

## Known Gaps

- Phase 2 features (Sequences, Daily/Streak Reminders, Glance widget) are intentionally deferred from v1 (see `PLAN.md`).
