# Simple Breathe - AGENTS.md

> Repo-specific engineering and verification contracts (`CLAUDE.md` is a symlink to this file; workspace rules live in `/Users/guy/dev/android/AGENTS.md`).

## Project & Stack
- **Package / Module:** `:app` (`com.happypuppy.simplebreathe`), `minSdk = 24` (with core library desugaring), `compileSdk = 37.1`, `targetSdk = 36` (enforced on release variants via `androidComponents`), JDK 17+ (JDK 21 for unit tests).
- **Stack:** Kotlin, Jetpack Compose + Material 3, Type-safe Navigation Compose, Koin, Room + KSP, DataStore Preferences, Media3 (`ExoPlayer` + `MediaSessionService`), `SoundPool` + `TextToSpeech`, `kotlinx-serialization-json`. See `gradle/libs.versions.toml` for versions and [README.md](README.md) for the user-facing overview.
- **Plan Tracker:** Read and update [PLAN.md](PLAN.md) across sessions.

## Commands & Emulator Target
Run from `/Users/guy/dev/android/wip/simple_breathe`:
- **Verify:** `./gradlew testDebugUnitTest lintDebug assembleDebug`
- **Canonical `Pixel_10` emulator port:** `emulator-5566` (always pass `-s emulator-5566`):
  ```bash
  adb -s emulator-5566 install -r app/build/outputs/apk/debug/app-debug.apk
  adb -s emulator-5566 shell am start -n com.happypuppy.simplebreathe/.MainActivity
  ```

## Repo-Specific Architecture & Contracts
- **Package Split:**
  - `domain/` - Pure Kotlin (zero Android imports): models, monotonic session engines (`BreathingSessionEngine`, `BreathHoldTestEngine`), and use cases (`CalculateStreakUseCase`, `AggregateProgressUseCase`).
  - `data/` - Room (`exercises`, `session_records`), DataStore preferences, repositories, and SAF JSON `BackupManager`.
  - `core/` - `MonotonicClock`, audio (`AudioCuePlayer`, `AmbientSoundPlayer`, `AudioFocusManager`, `BreathingPlaybackService`), `HapticsController`, and Compose theme/components (`tnum` figures on timers/counts, reduced-motion support).
  - `feature/` - Compose screens and ViewModels (`home`, `session`, `info`, `editor`, `progress`, `settings`, `navigation`).
- **Timing & Lifecycle Invariants:**
  - Never use `delay(1000)` to decrement breathing timers; always drive `BreathingSessionEngine` and `BreathHoldTestEngine` from `MonotonicClock`.
  - Always release `AudioFocus` (`AudioFocusManager`), stop `ExoPlayer` / `BreathingPlaybackService`, and clear `FLAG_KEEP_SCREEN_ON` on session stop, back navigation, or completion.
- **R8 Keep Targets (`app/proguard-rules.pro`):** Keeps `@Serializable` backup payloads (`data.backup.**`) and navigation routes (`feature.navigation.**`), Room (`data.local.**`), Koin modules (`di.**`), and `ViewModel` constructors.
- **Play Safety & Permissions:** Keep all audio/visual assets 100% original/Play-safe; declares no `INTERNET` permission. Supports `-PversionCode` / `-PversionName` (or `VERSION_CODE` / `VERSION_NAME`) with defaults `1` / `"1.0"`.

## Testing & Scope Notes
- Unit tests (JUnit 4, `kotlinx-coroutines-test`, Turbine) verify session engines deterministically with a fake `MonotonicClock` and test streak/chart buckets (`Day`/`Week`/`Month`/`Year`) across midnight and timezone boundaries.
- Phase 2 features (Sequences, Daily/Streak Reminders, Glance widget) are intentionally deferred from v1 (see [PLAN.md](PLAN.md)).

## Agent Execution
- Use subagents (`invoke_subagent`, `run_workflow`, `/swarm`) and/or Rex panes running separate `agy` instances (`rex split` / `rex window new ... -- agy -i "..."` or `agy -p "..."`) as needed when parallelism, context isolation, or a live monitorable session makes sense. Skip delegation for trivial edits; isolate concurrent writers via `workspace: "share"` or `git worktree add`, and follow `/Users/guy/dev/android/AGENTS.md` (Section 4) and `android-orchestration`.
- Prompt the user **one decision or action at a time** (multiple choice via `ask_question` when available, with `(Recommended)` first and a brief reason; see `/Users/guy/dev/android/AGENTS.md` Section 5).
- **UI Controls:** Prefer clear, recognizable icons over text labels in buttons, toolbars, and compact controls whenever the meaning is obvious (pair icon-only controls with localized `contentDescription`, tooltips where helpful, and `>= 48.dp` touch targets; keep concise text only when an icon alone would be ambiguous).
