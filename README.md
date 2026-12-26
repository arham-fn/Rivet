# RIVET

Offline-first personal operating system for Android (Jetpack Compose).

> Build consistency. Understand your patterns. Keep moving forward.

## About

**RIVET** combines tasks, daily planning, calendar scheduling, habits, goals, routines, focus sessions, life tracking, analytics, and an optional AI robot companion (**Aliya**) inside a dark graphite, precision-instrument interface.

- **Offline-first & private:** All data is stored locally on your device using Room and DataStore.
- **No hardcoded keys:** Optional Gemini AI uses your own API key configured inside the app.
- **Stack:** Kotlin · Jetpack Compose (BOM 2024.12.01) · Material 3 · Navigation Compose · Room · DataStore.

## Features

- **6 permanent bottom navigation destinations:** `Home`, `Tasks`, `Planner`, `Calendar`, `Habits`, `Life` (swipeable via `HorizontalPager` with animated cyan indicator).
- **Home command center:** Bento readiness deck, live `02 Tasks` with 1-tap completion & swipe-to-snooze, `03 Telemetry` donut & 7-day execution chart, and pull-to-refresh.
- **Tasks:** Priorities, search, filters, subtasks, bulk multi-select (`Complete` / `Tomorrow` / `Archive`), and 6s Undo.
- **Planner & Calendar:** Separate daily planning and chronological views sharing the same underlying data.
- **Habits:** Daily protocols with inline `+1`/`+5` logging and completion animations.
- **Life:** Goals, routines, focus timer, trackers, notes, and insights.
- **Aliya:** Industrial robotic companion with 24 distinguishable LED visor expressions and optional Gemini AI (`gemini-3.5-flash-lite` configurable).
- **Theme presets:** `Graphite Cyan` (default), `Midnight Lime`, `Arctic Steel`, `Ember Workshop`, `Monochrome`, `Warm Paper`.

## Build & Install

```powershell
# Build R8-optimized Release APK
gradle assembleRelease -x lintVitalRelease --offline

# Install via USB debugging
adb install -r app\build\outputs\apk\release\app-release.apk
adb shell am start -n com.future.life/com.future.life.MainActivity
```

## License

Personal project. Bundled fonts under `app/src/main/assets/licenses/`.
