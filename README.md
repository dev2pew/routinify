# Routinify

Routinify is a Kotlin Android app for one-time tasks, flexible recurring routines, historical version tracking, local reminders, and backup/restore.

## Stack

- Kotlin 2.3.21;
- Android Gradle Plugin 9.1.1;
- Jetpack Compose with Material 3 and `NavigationSuiteScaffold`;
- Room for structured local records;
- Preferences DataStore for user settings;
- AlarmManager-based local reminders.

## Current Architecture

- `MainActivity` is a thin platform entry point;
- `RoutinifyAppViewModel` owns screen state and actions;
- Compose UI is split across `app/src/main/java/cyou/lucky/routinify/ui/`;
- `RoutinifyEngine` contains the core domain rules and history logic;
- `RoutinifyRepository` persists aggregate state into Room + DataStore and imports legacy binary files once if needed.

## UX Highlights

- First-launch onboarding now supports both swipe navigation and explicit back/next actions;
- The onboarding layout now clears the status bar and bottom system navigation areas on first launch;
- Generic app chrome uses icon-only actions, while labels remain available through accessibility content descriptions;
- Task and routine editors use Material 3 date and time pickers instead of raw text-only scheduling;
- Routine recurrence editing now supports daily, weekly, monthly, custom weekday, and custom day-of-month schedules;
- Relative timestamps are shown alongside formatted absolute date/time values;
- Dashboard, Tasks, and Routines default to today-first sections, with remaining items moved into secondary sections;
- Dashboard cards can be hidden or restored from the top-right overflow menu, and the selection persists across restarts;
- Settings owns theme controls, help access, battery and system DND shortcuts, dynamic color, backup import/export actions, and a compact storage overview;
- Routine cards expose the current actionable occurrence directly, so subtask status changes do not require opening occurrences first;
- Routine occurrences are generated automatically inside the app flow, stay deduplicated, and no longer rely on a visible manual generate action;
- Task and routine cards now use compact icon-first actions with item-specific history, properties, version history, dismiss, archive, and safe hard-delete flows;
- Parent tasks and routine occurrences auto-resolve to `done`, `done late`, or `done partially` when the last required subtask is resolved;
- Routine freeze uses a reusable date-range dialog instead of a fixed `Pause 7d` action;
- Routine occurrences open from each routine card, default to oldest-first ordering, support a reversible sort action, and scroll to today when possible;
- Subtask chips open an action menu on tap and reset back to pending on long press when a status needs to be undone;
- The statistics screen now includes a status ring, recent completion bars, and a monthly heatmap, with all sections wrapped in persistent accordion cards and searchable journal/version audit panels collapsed by default;
- Do Not Disturb now targets user-facing system DND settings first and falls back safely if the device does not expose that screen.

## Storage And Backup

- Structured app data is stored in Room tables under `routinify.db`;
- User settings are stored in Preferences DataStore;
- Internal backups are still written as `routinify-backup.json` in the app files directory;
- Users can also export a JSON backup to a storage location they choose and later import it back into the app;
- Existing legacy files `routinify-data.bin` and `routinify-backup.bin` are imported automatically when the structured store is still empty.

## Build Hygiene

- Release builds enable `minifyEnabled` and `shrinkResources` to reduce packaged app size;
- Repo-local `.gradle-user/` and `.android-user/` directories are ignored and can be used for isolated Windows builds.

## Build And Test

Use a repo-local Gradle cache on Windows to avoid polluting the global cache:

```powershell
$env:GRADLE_USER_HOME=(Join-Path (Get-Location) '.gradle-user')
$env:ANDROID_USER_HOME=(Join-Path (Get-Location) '.android-user')

```

Main verification commands:

```powershell
.\gradlew.bat testDebugUnitTest --no-daemon --console=plain
.\gradlew.bat lintDebug --no-daemon --console=plain
.\gradlew.bat assembleDebug --no-daemon --console=plain
.\gradlew.bat connectedDebugAndroidTest --no-daemon --console=plain

```

`connectedDebugAndroidTest` requires a connected device or emulator.

## Permissions

- `POST_NOTIFICATIONS` for reminder delivery on Android 13+;
- `RECEIVE_BOOT_COMPLETED` to reschedule reminders after reboot;
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` for the optional battery-optimization flow.
