<img src="assets/icon.svg" width="64" height="64" alt="">

# RIVET

RIVET is a complete, private, **fully offline** life-management app for Android: habits, tasks, planner, routines, calendar, goals, trackers, notes, focus sessions, reminders, statistics, and deep personalization — all stored on-device.

- **Launcher name:** RIVET
- **Package:** `com.future.life` (kept for upgrade continuity)
- **Version:** 1.0.0 (versionCode 1)
- **Requirements:** Android 8.0+ (minSdk 26), targets Android 15 (targetSdk 35)
- **Release APK:** `dist/rivet-1.0.0.apk` (universal: arm64-v8a, armeabi-v7a, x86, x86_64)

---

## Privacy & offline guarantee

- There is **no `INTERNET` permission** in the manifest. The app cannot send or receive data even if it wanted to.
- No accounts, no cloud sync, no analytics, no telemetry, no ads.
- Android backup and device transfer are disabled (`allowBackup="false"`, `fullBackupContent="false"`, data-extraction rules excluded).
- All data lives in a local Room (SQLite) database plus local DataStore preferences inside the app's private storage. Uninstalling or clearing app storage permanently deletes everything.
- Permissions requested are only what reminders and focus timers need:
  - `POST_NOTIFICATIONS` — show local reminders/focus notifications (Android 13+).
  - `RECEIVE_BOOT_COMPLETED` — reschedule local reminders after a reboot.
  - `SCHEDULE_EXACT_ALARM` — fire reminders at the exact minute when the system allows it (falls back to inexact alarms otherwise; Settings shows a shortcut to grant it on Android 12+).

## Features

- **Home dashboard** — an action-first briefing: one next-step hero, then up to five focused modules: Today (tasks, habits, events, remaining blocks), Consistency (weekly and 4-week completion, an 84-day heatmap, and a recovery step), Reality Check (7/30-day planned vs. completed and time estimates), Life Log (context-aware tracker, focus, or item trend), and a rotating Insight that appears only when there is enough data.
- **Habits** — daily, specific-weekday, and times-per-week habits; streaks, skip vs. miss handling, archive (history frozen), weekly quotas, value/quantity logging, reminder times.
- **Tasks** — priorities, due dates/times, tags, views (Today/Upcoming/All/Completed), search/sort, notes, recurring series that clone the next occurrence on completion.
- **Planner** — day timeline of events, task slots, and routine blocks; quick add.
- **Routines** — reusable morning/evening/etc. routines with items; apply to a day to materialize scheduled activity blocks without overwriting completed ones.
- **Calendar** — month and agenda views, all-day/multi-day/timed events, daily/weekly/monthly/yearly/custom recurrence with exclusions and "until" cutoffs, reminders.
- **Life** — goals (milestones or manual progress, target dates), trackers (daily/weekly/monthly sums, numeric entries with units and progress), linked notes.
- **Notes** — search, category filter, pinning, link to a task, habit, event, or goal.
- **Focus Mode** — wall-clock timer that survives process death, session modes, pause/resume, finish early (after 60s) or discard, persistent notification, today's summary and recent sessions.
- **Insights** — 7/30/90-day range, task/focus/habit charts, focus minutes, study minutes, exercise sessions, habit consistency, productive days, day-by-day series; plus data-gated, non-causal observations (`plan_gap`, `best_weekday`, `focus_window`, `focus_day`, `recovery`) that rotate daily on Home.
- **Reminders** — per-habit, per-event (including all-day "morning of"), and per-routine notifications; boot/time/zone rescheduling; notification taps deep-link to the right screen.
- **Personalization** — default “Ink & Cardboard” palette (warm board `#E5E2DA` / paper `#F3F1EB`, near-black `#101111`, signal orange `#E8562D`), Archivo display and IBM Plex Sans body type, plus seven alternate palettes (Dayframe, Ink & Moss, Terracotta, Ocean Ink, Mulberry, Graphite, Eucalyptus); light/dark/system mode; compact density; animated theme transitions.
- **Color studio** — every palette is adapted per canvas through a WCAG contrast engine so accents stay luminous on dark backgrounds, deep and legible on light ones, and text never turns dark-on-dark. Custom accent, background, and surface colors open a picker with a saturation/brightness pad, hue slider, hex input, quick swatches, a live in-dialog app preview, and live contrast ratios (AA/AAA) for body text, card text, accent, and button labels.
- **Onboarding** — local-only acknowledgment before use.

## Install on a phone

1. Copy `dist/rivet-1.0.0.apk` to the device (or use `adb install dist/rivet-1.0.0.apk`).
2. Allow "install unknown apps" for your file manager/browser if prompted.
3. Open **RIVET**, complete onboarding, and grant notification permission (and exact-alarm access in Settings if you want minute-accurate reminders).

The APK is signed with a self-signed release key (APK Signature Scheme v2) and is not distributed through Google Play.

## Build from source

### Prerequisites

- JDK 17
- Android SDK with platform `android-35` and build-tools `35.0.0`
- Gradle 8.9 (or use the wrapper if you add one; this project was built with the standalone Gradle 8.9 install)

In this workspace the toolchain lives at:

```
JDK:    C:\Users\ATOM\android-build\jdk\jdk-17.0.21.1+2
Gradle: C:\Users\ATOM\android-build\gradle-8.9\bin\gradle.bat
SDK:    C:\Users\ATOM\android-build\sdk
```

PowerShell example (set the environment for every new shell):

```powershell
$env:JAVA_HOME="C:\Users\ATOM\android-build\jdk\jdk-17.0.21.1+2"
$env:ANDROID_HOME="C:\Users\ATOM\android-build\sdk"
$env:ANDROID_SDK_ROOT=$env:ANDROID_HOME

# Unit tests (59 tests: recurrence, habit/task/stats/dashboard math, insights, personas)
& "C:\Users\ATOM\android-build\gradle-8.9\bin\gradle.bat" testDebugUnitTest --console=plain

# Debug APK
& "C:\Users\ATOM\android-build\gradle-8.9\bin\gradle.bat" assembleDebug --console=plain

# Signed, minified release APK (requires keystore.properties, see below)
& "C:\Users\ATOM\android-build\gradle-8.9\bin\gradle.bat" assembleRelease --console=plain
```

Add `--offline` once dependencies are cached.

Outputs:

- Debug: `app/build/outputs/apk/debug/app-debug.apk`
- Release: `app/build/outputs/apk/release/app-release.apk`

### Signing

Release signing is configured through `keystore.properties` in the project root (git-ignored) with:

```properties
storeFile=<path to .jks>
storePassword=<password>
keyAlias=future
keyPassword=<password>
```

For this build the keystore was generated outside the repository:

- Keystore: `C:\Users\ATOM\android-build\keys\future-release.jks` (RSA 2048, alias `future`, validity 10,000 days)
- Credentials: `keystore.properties` in this project root (ignored by git)
- Certificate SHA-256: `a95472b2fb2b129236738bb26c3d4b8437a3b8e2489151ede5edb889ab3f1403`

**Keep the keystore and `keystore.properties` safe and back them up privately.** Android only accepts updates signed with the same key; if the key is lost you must uninstall the app (losing local data) before installing a build with a new key. Never commit either file. If `keystore.properties` is absent, the release build falls back to debug signing so the project still builds.

### Project layout

```
app/src/main/java/com/future/life/
  MainActivity.kt          Edge-to-edge activity, splash, route intents
  data/db/                 Room entities, DAOs, converters, database
  data/prefs/              DataStore preferences (theme, timer, personalization)
  data/repository/         LifeRepository, DashboardRepository, FocusController
  domain/                  Pure logic: RecurrenceEngine, HabitMath, TaskMath,
                           StatsMath, GoalMath, DashboardMath, InsightEngine,
                           Persona, DateUtils, Models
  notify/                  AlarmManager reminders, boot receiver, notifications
  ui/                      AppRoot/navigation, theme, shared components, screens
app/src/main/res/font/     Bundled Archivo and IBM Plex Sans fonts
app/src/main/assets/licenses/  Font OFL license texts
app/src/test/java/com/future/life/domain/
  RecurrenceEngineTest.kt  HabitMathTest.kt  TaskMathTest.kt  StatsMathTest.kt
  DashboardMathTest.kt     InsightEngineTest.kt  PersonaEngineTest.kt
```

Domain math (`RecurrenceEngine`, `HabitMath`, `TaskMath`, `StatsMath`, `DashboardMath`, `InsightEngine`, `PersonaEngine`) is pure Kotlin and covered by JVM unit tests.

## Verification performed

- `testDebugUnitTest`: **59 tests, all passing** (recurrence expansion incl. DST and multi-day events, habit streaks/skips/specific-days/weekly quotas, task overdue/views/tags/sort/search, goal/tracker/daily-progress/range stats, dashboard hero/consistency/recovery/reality/life-log math, insight eligibility/rotation/wording, persona metadata).
- `assembleDebug` and `assembleRelease`: **successful** (R8 minification + resource shrinking; warnings limited to deprecated mirrored Material icons and one always-true condition check).
- `apksigner verify`: **Verifies**, APK Signature Scheme v2, one signer (`CN=Future`, RSA 2048).
- `aapt2 dump badging`: package `com.future.life`, versionName `1.0.0`, minSdk 26, targetSdk 35; permissions limited to `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, `SCHEDULE_EXACT_ALARM` (plus the auto-generated non-exported dynamic-receiver permission) — **no `INTERNET`**.
- Release APK SHA-256: `7FA086124D3B5C4799F7ABBA706C94A97BECB70233C8E484D3F0E0BA6293A4CE` (`dist/rivet-1.0.0.apk`, 2,389,765 bytes).

## App icon

The launcher icon is a custom sticker-sheet adaptive icon (`mipmap-anydpi-v26/ic_launcher.xml`): a warm yellow field `#FFD23F` with offset darker dots, plus a tilted pink rounded note `#FF5D8F` carrying a hard ink offset shadow, two ink eyes, and a checkmark smile. It ships a monochrome layer for Android 13+ themed icons; the splash screen uses the same pink sticker on the matching yellow background, and the notification icon is a white version of the face. Source preview: `assets/icon.svg`.

### Not verified here

No Android emulator, AVD, or physical device was available in the build environment, so runtime UI flows, notifications on-device, and process-death recovery were **not exercised on a device**. Recommended first-run check on a phone:

1. Complete onboarding; switch mode/palette, open a custom colour picker (pad, hue, hex, live preview, contrast badges) and restart the app to confirm persistence.
2. Create a habit and event with reminders a few minutes ahead; confirm notification and tap-to-open routing; reboot and confirm rescheduling.
3. Start a focus session, lock the phone, and confirm the timer continues accurately; test pause/resume/finish early.
4. Create a recurring task and complete it; confirm the next occurrence appears. Apply a routine and confirm completed blocks are preserved.
5. Log a tracker entry and check Life/Insights numbers update.
