<p align="center">
  <img src="assets/brand/rivet_aliya_launcher_icon_512.png" width="120" alt="RIVET Launcher Icon" />
</p>

<h1 align="center">RIVET</h1>

<p align="center">
  <strong>Offline-first industrial personal operating system for Android (Jetpack Compose).</strong><br/>
  Build consistency. Understand your patterns. Keep moving forward.
</p>

<p align="center">
  <img src="assets/brand/rivet_splash_animation_preview.gif" width="260" alt="RIVET Splash Preview" />
</p>

---

## About

**RIVET** combines tasks, daily planning, calendar scheduling, habits, goals, routines, focus sessions, life tracking, analytics, and an optional AI robot companion (**Aliya**) inside a precision-instrument, dark graphite interface.

- **Offline-first & private:** Your data stays on your device in Room + DataStore.
- **No hardcoded keys:** Optional Gemini AI integration uses your own API key configured inside the app.
- **Built with:** Kotlin, Jetpack Compose (BOM 2024.12.01), Material 3, Navigation Compose, Room, DataStore.

## Core Architecture

### 6 Permanent Bottom Navigation Destinations
1. **Home** — Daily command center with Bento readiness deck, `02 Tasks`, `03 Telemetry` donut & 7-day execution chart, and pull-to-refresh.
2. **Tasks** — Full task manager with priorities, search, filters, subtasks, bulk multi-select (`Complete` / `Tomorrow` / `Archive`), and 6s Undo.
3. **Planner** — Daily planning and time-block allocation.
4. **Calendar** — Month, Week, Day, and Upcoming chronological views.
5. **Habits** — Daily protocols with inline `+1`/`+5` logging and hero completion burst.
6. **Life** — Goals, routines, focus timer, trackers, notes, and analytics.

### Aliya (Robot Companion)
- **Industrial robotic design** with brushed-metal casing, dual actuator pods, corner rivets, recessed dark optic visor, and cyan LED expressions.
- **24 distinguishable facial expressions** communicated through her face (no written mood labels).
- **Optional Gemini AI** (`gemini-3.5-flash-lite` configurable) via **Settings → Aliya AI (Gemini)**, reading live RIVET task/habit context with full offline fallback.

### Theme Presets (Graphite Cyan Default)
`Graphite Cyan` · `Midnight Lime` · `Arctic Steel` · `Ember Workshop` · `Monochrome` · `Warm Paper`

## Brand Assets

All brand assets are included under [`assets/brand/`](assets/brand/):
- `rivet_aliya_launcher_icon_1024.png`
- `rivet_aliya_launcher_icon_512.png`
- `rivet_splash_animation_preview.gif`
- `rivet_splash_reference_1080x1920.png`
- `RIVET_BRAND_ASSETS_README.txt`

## Build & Install

```powershell
# Build R8-optimized Release APK
gradle assembleRelease -x lintVitalRelease --offline

# Install on connected Android device
adb install -r app\build\outputs\apk\release\app-release.apk
adb shell am start -n com.future.life/com.future.life.MainActivity
```

## License

Local personal project. Fonts under `app/src/main/assets/licenses/`.
