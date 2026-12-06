# Simple Breathe - Implementation Plan & Progress Tracker

This document tracks the end-to-end build of **Simple Breathe** (`com.happypuppy.simplebreathe`), a clean native Android breathing app in Kotlin and Jetpack Compose modeled on the specification bundle in `/Users/guy/dev/eval/rea/_reference/breathe/kotlin-handoff/`.

Use this file to resume cleanly across sessions. Check off tasks as each milestone is implemented and verified, and append brief entries to the **Session Log** at the bottom.

---

## 1. Locked-In Scope & Decisions

| Area | Decision |
| --- | --- |
| App Name | **Simple Breathe** |
| Package / Application ID | `com.happypuppy.simplebreathe` |
| Project Directory | `/Users/guy/dev/android/simple_breathe` |
| SDK Levels | `minSdk = 24` (with core library desugaring for `java.time`), `compileSdk = 37.1`, `targetSdk = 36` |
| Visual Theme | Custom calm Material 3 palette (System default, with System / Light / Dark switcher) + curated accessible exercise card colors; edge-to-edge UI |
| Core v1 Features | 4 built-in exercises (Equal `4-0-4-0`, Box `4-4-4-4`, 4-7-8 `4-7-8-0`, Breath Holding Test), Exercise Info + quick settings sheet, Custom Patterns (create/edit/reorder/delete + preset chips + >60s hold safety warning), Progress & Streaks (Breathing + Breath Hold stats, Day/Week/Month/Year custom Compose `Canvas` bar chart, manual edit/delete), Settings (theme, audio/haptics, display toggles, SAF JSON Backup/Restore, Reset All Data), About screen |
| Deferred (Post-v1) | Sequences, Daily/Streak Reminders (`AlarmManager`), Home-screen Glance Widget |
| Explicit Non-Goals | In-app billing/tips, cross-app promos, Firebase Analytics/Crashlytics, cloud sync, Wear OS, rating prompts |
| Session Experience | Expanding/contracting concentric circles + outer progress arc in Compose `Canvas` (respects reduced motion), all 4 display toggles (`Start Instantly`, `Hide Countdown`, `Hide Timer`, `Hide Cycle Indicator`), phase-distinct haptics, `FLAG_KEEP_SCREEN_ON`, foreground `MediaSessionService` (`mediaPlayback`) for screen-off continuity |
| Audio & Assets | 100% original / Play-safe: synthesized bell & end-bell WAVs (`SoundPool`), Android `TextToSpeech` voice cues, procedural seamless ambient WAV loops (`Media3 ExoPlayer`), original Compose visuals and `res/values/strings.xml` copy |
| Tech Stack | Kotlin 2.x, Gradle Kotlin DSL + Version Catalog, Jetpack Compose BOM + Material 3, Type-safe Navigation Compose, **Koin** DI, **Room + KSP**, **DataStore Preferences**, `kotlinx-serialization-json`, **Media3 ExoPlayer + MediaSessionService**, custom Compose `Canvas` charts |
| Verification | JUnit + `kotlinx-coroutines-test` + Turbine unit tests, `./gradlew testDebugUnitTest`, `./gradlew lintDebug`, `./gradlew assembleDebug`, and `Pixel_10` emulator smoke test (explicit `-s emulator-NNNN`, `-read-only`, never physical phone) |
| Play Store Listing | Explicitly mention **100% offline and ad-free** (no ads, no accounts, no internet permission) in both the short and full Play Store descriptions |

---

## 2. Package Architecture

```text
app/src/main/java/com/happypuppy/simplebreathe/
├── SimpleBreatheApp.kt
├── MainActivity.kt
├── di/
│   └── AppModules.kt                    # Koin modules (data, domain, audio/haptics, viewModels)
├── core/
│   ├── audio/
│   │   ├── AudioCatalog.kt              # Cue modes & ambient sound track metadata
│   │   ├── AudioCuePlayer.kt            # SoundPool bell cues + TextToSpeech voice cues
│   │   ├── AmbientSoundPlayer.kt        # Media3 ExoPlayer looping ambient audio + gain
│   │   ├── AudioFocusManager.kt         # AudioFocusRequest handling (loss, transient, duck)
│   │   └── BreathingPlaybackService.kt  # Foreground MediaSessionService (mediaPlayback)
│   ├── haptics/
│   │   └── HapticsController.kt         # VibrationEffect (API 26+) + API 24-25 fallback
│   ├── time/
│   │   └── MonotonicClock.kt            # SystemClock.elapsedRealtime() abstraction
│   └── ui/
│       ├── theme/                       # Color, Type (tnum), Shape, Theme, ExerciseColors
│       └── components/                  # ExerciseCard, ColorPicker, CycleSlider, PhaseDurationPicker, SettingsCards
├── data/
│   ├── local/
│   │   ├── BreatheDatabase.kt           # Room DB + 4 default exercises pre-population
│   │   ├── Converters.kt                # SessionKind Room TypeConverter
│   │   ├── entity/                      # ExerciseEntity, SessionRecordEntity
│   │   └── dao/                         # ExerciseDao, SessionRecordDao
│   ├── prefs/
│   │   └── UserPreferencesRepository.kt # DataStore Preferences
│   ├── backup/
│   │   └── BackupManager.kt             # Versioned JSON export/import via SAF + Room transaction
│   └── repository/
│       ├── ExerciseRepository.kt
│       └── ProgressRepository.kt
├── domain/
│   ├── model/                           # Exercise, BreathingPhase, SessionRecord, StreakStats, ProgressBucket, UserPreferences
│   ├── engine/
│   │   ├── BreathingSessionEngine.kt    # Pure-Kotlin monotonic breathing state machine
│   │   └── BreathHoldTestEngine.kt      # Prep cycles + count-up stopwatch hold engine
│   └── usecase/
│       ├── CalculateStreakUseCase.kt
│       └── AggregateProgressUseCase.kt  # Day / Week / Month / Year bucket math
└── feature/
    ├── navigation/
    │   └── AppNavHost.kt                # Type-safe routes + 3-tab bottom bar scaffold
    ├── home/
    │   ├── DefaultExercisesScreen.kt
    │   ├── CustomExercisesScreen.kt
    │   ├── ExercisesViewModel.kt
    │   └── ExerciseQuickSettingsSheet.kt
    ├── session/
    │   ├── BreathingSessionScreen.kt
    │   ├── BreathingSessionViewModel.kt
    │   ├── BreathingCanvas.kt           # Concentric circles + outer progress arc + completion animation
    │   └── AmbientSoundSheet.kt
    ├── info/
    │   └── ExerciseInfoScreen.kt
    ├── editor/
    │   ├── CustomExerciseEditorScreen.kt
    │   └── CustomExerciseEditorViewModel.kt
    ├── progress/
    │   ├── ProgressScreen.kt
    │   ├── ProgressViewModel.kt
    │   ├── ProgressBarChart.kt          # Custom Compose Canvas bar chart
    │   └── EditProgressScreen.kt
    └── settings/
        ├── SettingsScreen.kt
        ├── SettingsViewModel.kt
        └── AboutScreen.kt
```

---

## 3. Milestones & Progress Checklist

### Milestone 0: Workspace Setup & Plan Tracker
- [x] Create `/Users/guy/dev/android/simple_breathe` directory
- [x] Write this persistent milestone plan and progress tracker (`PLAN.md`)

### Milestone 1: Project Scaffold & Data Layer
- [x] Initialize git repository, `.gitignore`, MIT `LICENSE`, `README.md`, `AGENTS.md` + `CLAUDE.md -> AGENTS.md` symlink, and run `sync-skills.sh`
- [x] Scaffold Gradle Kotlin DSL project (`settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, Gradle wrapper, `app/build.gradle.kts`, `app/proguard-rules.pro`)
- [x] Configure minimal `AndroidManifest.xml` (`VIBRATE`, `WAKE_LOCK`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `POST_NOTIFICATIONS`; no `INTERNET` or unused permissions)
- [x] Implement domain models (`Exercise`, `SessionRecord`, `SessionKind`, `UserPreferences`, `ThemeMode`, `CueMode`, `StreakStats`, `ProgressPeriod`, `ProgressBucket`, `ProgressSummary`)
- [x] Implement Room layer (`ExerciseEntity`, `SessionRecordEntity`, `Converters`, `ExerciseDao`, `SessionRecordDao`, `BreatheDatabase` with 4 default exercises pre-populated in `onCreate`)
- [x] Implement `UserPreferencesRepository` (DataStore Preferences)
- [x] Implement `ExerciseRepository`, `ProgressRepository`, `CalculateStreakUseCase`, `AggregateProgressUseCase`, and `BackupManager` (versioned JSON schema v1 with full pre-parse validation and Room `withTransaction` replace)
- [x] Implement Koin DI modules (`AppModules.kt`) and `SimpleBreatheApp`
- [x] Write unit tests:
  - [x] `CalculateStreakUseCaseTest` (empty, single day, consecutive days, gap reset, yesterday active streak, multiple sessions per day, midnight/timezone boundary, longest streak)
  - [x] `AggregateProgressUseCaseTest` (Day 24h, Week Mon-Sun, Month 28-31d, Year 12m, Breathing vs Breath Hold separation, totals and averages)
  - [x] `BackupManagerTest` (round-trip JSON serialization, invalid schema version rejection, malformed JSON rejection without mutating state)
- [x] Verify Milestone 1: `./gradlew testDebugUnitTest` passes

### Milestone 2: Pure-Kotlin Session Engines
- [x] Implement `MonotonicClock` interface + `SystemMonotonicClock` (`SystemClock.elapsedRealtime()`)
- [x] Implement `BreathingSessionEngine` (pure Kotlin, injected `MonotonicClock` + dispatcher, `StateFlow<BreathingSessionState>` + `SharedFlow<BreathingSessionEvent>`):
  - [x] `RELAX` (3s) -> `FOCUS` (3s) -> `INHALE` / `HOLD_IN` / `EXHALE` / `HOLD_OUT` cycles -> `COMPLETED`
  - [x] Skip zero-duration holds (`holdAfterInhaleMs == 0` / `holdAfterExhaleMs == 0`)
  - [x] `startInstantly` toggle skips `RELAX` and `FOCUS`
  - [x] Drift-free monotonic `pause()` / `resume()` accounting
  - [x] Phase transition cue/haptic event emission and one-shot `SessionCompleted` event only on natural completion (never on cancel/abort)
- [x] Implement `BreathHoldTestEngine`:
  - [x] Optional `RELAX` -> configurable `prepCycles` (`PREP_INHALE` / `PREP_EXHALE`) -> `DEEP_BREATH` (3s) -> count-up monotonic `HOLDING` stopwatch
  - [x] `stopAndSave()` freezes elapsed ms, enters `COMPLETED`, emits `BreathHoldCompleted`
  - [x] `cancel()` aborts cleanly without emitting save event
- [x] Write deterministic unit tests with fake `MonotonicClock` + Turbine:
  - [x] `BreathingSessionEngineTest` (Equal 4-0-4-0, Box 4-4-4-4, 4-7-8-0, zero-hold skipping, `startInstantly`, pause/resume without drift across multi-second pauses, cancel does not emit completion, phase events order, total planned duration)
  - [x] `BreathHoldTestEngineTest` (0 prep cycles vs 2 prep cycles, `startInstantly`, stopwatch count-up accuracy, pause/resume or stop-and-save precision, cancel does not save)
- [x] Verify Milestone 2: `./gradlew testDebugUnitTest` passes

### Milestone 3: Audio, Haptics & Foreground Playback Service
- [x] Generate 100% original clean WAV assets into `app/src/main/res/raw/`:
  - [x] `cue_bell.wav` (gentle harmonic singing-bowl/bell chime, ~1.8s)
  - [x] `cue_end_bell.wav` (warm resonant completion bell, ~3.5s)
  - [x] Seamless procedural looping ambient tracks: `ambient_soft_rain.wav`, `ambient_ocean_waves.wav`, `ambient_forest_wind.wav`, `ambient_warm_drone.wav`
- [x] Implement `AudioCatalog` metadata
- [x] Implement `AudioCuePlayer`:
  - [x] `SoundPool` preloading for Bell cues (zero latency, clean stream replacement)
  - [x] Android `TextToSpeech` for Voice cues (`QUEUE_FLUSH` so short phases never queue stale speech)
  - [x] Respects mute state and releases resources cleanly
- [x] Implement `AmbientSoundPlayer` (`Media3 ExoPlayer` with `Player.REPEAT_MODE_ONE`, live `volume` gain control, ducking multiplier, clean release)
- [x] Implement `AudioFocusManager` (`AUDIOFOCUS_GAIN`, pause on loss/transient loss, duck ambient on transient-can-duck, abandon focus on stop)
- [x] Implement `BreathingPlaybackService` (foreground `MediaSessionService`, `foregroundServiceType="mediaPlayback"`, notification channel, active session notification with Pause/Resume & Stop actions, guaranteed `stopSelf()` teardown)
- [x] Implement `HapticsController` (`VibratorManager` / `Vibrator`, `VibrationEffect` API 26+ with API 24-25 fallback, `hasVibrator()` check, distinct inhale/hold/exhale/complete patterns)
- [x] Write unit tests for `AudioCatalog`, `AudioFocusManager` state mapping / cue routing logic
- [x] Verify Milestone 3: `./gradlew testDebugUnitTest assembleDebug` passes

### Milestone 4: Jetpack Compose UI & Navigation
- [x] Build Material 3 theme (`Color.kt`, `Type.kt` with `tnum` on dynamic numbers, `Shape.kt`, `Theme.kt`, `ExerciseColors.kt`) and externalized `res/values/strings.xml` (XML entities, zero hardcoded user-facing strings)
- [x] Build reusable components (`ExerciseCard`, `ColorSwatchPicker`, `PhaseDurationPicker`, `CycleCountSelector`, M3 Expressive grouped Settings cards)
- [x] Build Navigation (`AppNavHost.kt` with type-safe `@Serializable` routes, 3-tab bottom bar `Default` / `Custom` / `Progress`, top bar with Settings action, pushed full-screen routes hiding bottom bar)
- [x] Implement **Default Exercises** tab + **ExerciseQuickSettingsSheet** + **ExerciseInfoScreen**
- [x] Implement **Custom Patterns** tab (grid + Create card + move/reorder persisted via `sortOrder` + edit/delete) + **CustomExerciseEditorScreen** (name, suggested presets, 4 phase pickers, >60s hold safety warning banner, cycle slider with total duration, color swatch picker, collapsible info fields)
- [x] Implement **BreathingSessionScreen** + **BreathingSessionViewModel** + **BreathingCanvas** + **AmbientSoundSheet**:
  - [x] Concentric circles + outer progress arc driven by monotonic `phaseProgress` (and reduced-motion safe fallback)
  - [x] Animated completion checkmark + Repeat / Done buttons
  - [x] Breath Hold Test stopwatch (`mm:ss.t`) + Stop & Save button + Back cancels without saving
  - [x] Top bar: Back/Close, title, Mute toggle, Ambient Sound sheet toggle
  - [x] Honors all 4 display toggles (`startInstantly`, `hideCountdown`, `hideTimer`, `hideCycleIndicator`)
  - [x] `FLAG_KEEP_SCREEN_ON` while active; guaranteed audio/service/focus teardown on exit or completion
- [x] Implement **ProgressScreen** + **ProgressViewModel** + **ProgressBarChart** (custom Compose `Canvas` bar chart, Breathing vs Breath Hold toggle, Day/Week/Month/Year filters with prev/next date navigation, Total & Avg headers) + **EditProgressScreen** (list + delete/edit duration)
- [x] Implement **SettingsScreen** + **SettingsViewModel** + **AboutScreen** (Theme, Guided Breathing cue mode, Ambient track + volume slider, Vibration toggle with hardware check, 4 Exercise display toggles, SAF JSON Export/Import with overwrite confirmation, Reset All Data confirmation)
- [x] Add automated UX/ViewModel tests (WCAG contrast test on palette/card colors, ViewModel state tests)
- [x] Verify Milestone 4: `./gradlew testDebugUnitTest lintDebug assembleDebug` passes

### Milestone 5: End-to-End Verification & `Pixel_10` Smoke Test
- [x] Run full local checks: `./gradlew testDebugUnitTest lintDebug assembleDebug`
- [x] Boot or reuse `Pixel_10` emulator (`-read-only`, explicit `-s emulator-5566`, never physical phone)
- [x] Install debug APK and run smoke test checklist:
  - [x] Launch each default exercise (Equal, Box, 4-7-8) and verify animation + Pause/Resume
  - [x] Create and complete a short 1-cycle custom pattern (`QuickTest`), confirm it saves to Progress and increments Streak
  - [x] Run a Breath Hold Test, tap Stop & Save, confirm Breath Hold stats update
  - [x] Toggle Light/Dark theme in Settings and verify UI updates cleanly
  - [x] Verify audio focus and foreground notification stop cleanly on session exit
  - [x] Inspect `logcat` for zero crashes, zero unhandled exceptions, and clean lifecycle teardown
- [x] Update `PLAN.md` final status and summarize results

---

## 4. Verification Commands

Run from `/Users/guy/dev/android/simple_breathe`:

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

Emulator smoke test (dedicated `Pixel_10` port `5566`, never bare `adb`):

```bash
adb -s emulator-5566 install -r app/build/outputs/apk/debug/app-debug.apk
adb -s emulator-5566 shell am start -n com.happypuppy.simplebreathe/.MainActivity
```

---

## 5. Session Log

- **2026-11-29 (Session 1)**: Completed requirements interview, created `/Users/guy/dev/android/simple_breathe`, initialized `PLAN.md`, and completed Milestones 1 through 5 (Gradle scaffold, Room + DataStore + SAF JSON backup, monotonic `BreathingSessionEngine` & `BreathHoldTestEngine`, synthesized WAV chimes + procedural ambient loops + Media3 `BreathingPlaybackService` + `HapticsController`, full Material 3 Compose UI + custom `Canvas` breathing visual and bar charts). Verified with `./gradlew testDebugUnitTest lintDebug assembleDebug` and a 7-step interactive `Pixel_10` (`emulator-5566`) smoke test (also caught and fixed a 2-column `ExerciseCard` button clipping bug on phone width). Ready for initial git commit or optional Phase 2 work (Sequences, Reminders, Glance Widget).
- **2026-12-06 (v1.1.0)**: Synthesized 100% original `cue_inhale.wav` (brighter ascending 528->660 Hz chime) and `cue_exhale.wav` (warmer descending 440->352 Hz chime), added `BellSound` mapping in `AudioCatalog`, updated `AudioCuePlayer` with per-sound `SoundPool` load tracking and pending first-cue playback, extracted phase-to-cue mappers in `BreathingSessionViewModel`, added unit tests in `AudioCatalogAndFocusTest`, and bumped version to `1.1.0` (`versionCode = 2`).
