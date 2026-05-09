# Routinify

Routinify is a Kotlin Android app for one-time tasks, recurring routines, historical version tracking, local reminders, and backup/restore.

## Stack

- Kotlin 2.3.21
- Android Gradle Plugin 9.2.0
- Jetpack Compose with Material 3 and `NavigationSuiteScaffold`
- Room for structured local records
- Preferences DataStore for user settings
- AlarmManager-based local reminders

## Current Architecture

- `MainActivity` is a thin platform entry point.
- `RoutinifyAppViewModel` owns screen state and actions.
- Compose UI is split across `app/src/main/java/cyou/lucky/routinify/ui/`.
- `RoutinifyEngine` contains the core domain rules and history logic.
- `RoutinifyRepository` persists aggregate state into Room + DataStore and imports legacy binary files once if needed.

## Storage And Backup

- Structured app data is stored in Room tables under `routinify.db`.
- User settings are stored in Preferences DataStore.
- New backups are written as `routinify-backup.json` in the app files directory.
- Existing legacy files `routinify-data.bin` and `routinify-backup.bin` are imported automatically when the structured store is still empty.

## Build And Test

Use a repo-local Gradle cache on Windows to avoid polluting the global cache:

```powershell
$env:GRADLE_USER_HOME=(Join-Path (Get-Location) '.gradle-user')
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

- `POST_NOTIFICATIONS` for reminder delivery on Android 13+
- `RECEIVE_BOOT_COMPLETED` to reschedule reminders after reboot
- `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` for the optional battery-optimization flow
