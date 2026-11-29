# Simple Breathe

A calm, offline-first, ad-free native Android breathing exercise app built with Kotlin and Jetpack Compose.

*In development.*

## Features

- **4 Built-In Exercises**: Equal Breathing (4-4), Box Breathing (4-4-4-4), 4-7-8 Breathing (4-7-8), and a Breath Holding Test with configurable preparation cycles.
- **Custom Patterns**: Create, edit, reorder, and delete custom 4-phase breathing patterns with quick presets, card colors, and >60s hold safety warnings.
- **Guided Session Player**: Smooth concentric Compose Canvas animation, monotonic drift-free timing, synthesized bell cues (`SoundPool`), Android `TextToSpeech` voice cues, procedural ambient loops (`Media3 ExoPlayer`), phase haptics, display toggles, and foreground media playback continuity when the screen turns off.
- **Progress & Streaks**: Room-backed history, current and longest streaks, interactive Day/Week/Month/Year bar charts, Breath Hold Test stats, and manual record editing.
- **Private & Local**: 100% offline, ad-free, zero internet permission, zero trackers, and local JSON backup/restore via Storage Access Framework (SAF).

## Privacy

Simple Breathe stores all exercises, session records, and preferences strictly on your device. It declares no `INTERNET` permission and sends no data anywhere.

## Requirements

- Android 7.0 (API 24) or higher (`targetSdk = 36`)
- JDK 17+ (JDK 21 for unit tests)

## Tech Stack

- Kotlin 2.x, Coroutines & Flow
- Jetpack Compose + Material 3 + Type-safe Navigation Compose
- Koin dependency injection
- Room + KSP and Jetpack DataStore Preferences
- AndroidX Media3 (`media3-exoplayer`, `media3-session`) + `SoundPool` + `TextToSpeech`
- `kotlinx-serialization-json`

## Building & Testing

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

See [PLAN.md](PLAN.md) for the milestone checklist and progress log.

## License

[MIT](LICENSE)
