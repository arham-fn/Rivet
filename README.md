# RIVET

An offline-first personal operating system for Android, built with Kotlin and Jetpack Compose.

> Plan. Focus. Execute.

## About

**RIVET** brings your tasks, daily planning, calendar, habits, goals, routines, focus timer, life tracking, analytics, and an animated robotic companion (**Aliya**) into a single dark-graphite, precision-instrument interface.

- **Local-first & private:** Every task, habit, event, note, and goal is stored on your phone in Room and DataStore, with no account, cloud sync, or analytics.
- **No hardcoded keys:** If you add your own Google Gemini API key inside the app, Aliya chat sends your message and some app context (including task titles) to Google.
- **Tech stack:** Kotlin · Jetpack Compose (BOM 2024.12.01) · Material 3 · Navigation Compose · Room · DataStore.

## Key Features

### Navigation & Shell
- **6 permanent bottom navigation destinations:** `Home`, `Tasks`, `Planner`, `Calendar`, `Habits`, and `Life` — swipeable via `HorizontalPager` with a real-time sliding cyan indicator.
- **Animated boot screen:** Cold-start sequence featuring the blinking hex mascot icon before fading cleanly into Home (tap to skip).
- **One-handed & Calm modes:** Shift top content into thumb reach or reduce motion and haptics in one tap.

### Home Command Center
- **Bento readiness deck:** Live task completion donut ring, overdue counter, and quick jumps into Habits and Planner blocks.
- **02 Tasks:** Queue sorted by overdue → due today → priority, with 1-tap checkbox completion, swipe right to complete, swipe left to snooze to tomorrow, and 6-second Undo.
- **03 Telemetry:** Task breakdown donut chart (`DONE`, `OVERDUE`, `TODAY`, `QUEUE`) and a 7-day execution bar chart with `AVG`, `BEST`, and active-day stats.
- **Pull-to-refresh** and **1-tap global Search** across tasks, habits, and notes.

### Productivity Modules
- **Tasks:** Priorities, categories, tags, search, subtasks, recurrence, and long-press bulk multi-select (`Complete`, `Tomorrow`, `Archive`).
- **Planner:** Daily planning and time-block allocation synchronized with Calendar and Tasks.
- **Calendar:** Month, Week, Day, and Upcoming chronological views.
- **Habits:** Daily protocols with inline `+1`/`+5` quick logging, swipe right (done) / left (neutral skip), and squash-and-stretch particle completion animation.
- **Life:** Goals, routines, focus timer, custom trackers, journal/notes, and trend insights.

### Aliya (Animated Companion & Optional AI)
- **Native Compose Canvas rig:** Graphite & cyan OLED display face with continuous idle bobbing, head tilt, antenna sway, gaze drift, and double-blinking across **24 distinguishable expressions**.
- **Automatic mood engine:** Reacts automatically to overdue tasks, completion, time of day, snoozing, and chat phrases — mood persists in DataStore.
- **8 personality presets:** `Tsundere` (default), `Assistant`, `Friend`, `Trainer`, `Motivator`, `Strategist`, `Calm`, and `Playful`, plus a customizable display name and dismissible proactive chat bubbles.
- **Optional Gemini AI:** Tap Aliya in the Home header to chat using live RIVET context (`gemini-3.5-flash-lite` default, configurable in **Settings → Aliya Companion**).

### Appearance & Feedback
- **23 coordinated theme presets** with independent light & dark palettes, including `Graphite Cyan` (default), `Midnight Lime`, `Arctic Steel`, `Ember Workshop`, `Monochrome`, `Warm Paper`, `Electric Violet`, `Signal Red`, `Deep Teal`, `Solar Gold`, `Rose Quartz`, `Cobalt Blue`, `Copper Alloy`, and `Glacier Mint`.
- **Haptics & Sound cues:** Custom `VibrationEffect` waveforms and synthesized `ToneGenerator` chimes with **Test haptic** / **Test sound** buttons in **Settings → Comfort & motion**.
- **Launcher App Shortcuts:** Long-press the app icon for quick access to **Add task**, **Focus**, and **Search**.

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
