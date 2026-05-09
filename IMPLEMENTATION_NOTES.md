# Routinify implementation notes

This project was reconstructed from `17_05_46.md` with `parse.py` and then extended into a local-first Jetpack Compose Android app.

Implemented scope:

- task creation, editing, soft deletion, reopening, completion, done-late handling, and subtasks;
- routine creation, editing with immutable versioning, pause/resume, and generated occurrence records;
- local journal/audit records for meaningful user and system actions;
- deadline validation, missed-item transition logic, and deadline extension support in the domain layer;
- dashboard summaries, task/routine screens, statistics screen, help pages, onboarding, and settings;
- battery-optimization prompt and settings status mapping with safe uncertain-state handling;
- Do Not Disturb redirection and app quiet-hours awareness for notifications;
- local notification scheduling through `AlarmManager.setWindow` to avoid unnecessary exact/background work;
- boot/package-replaced receiver for lightweight notification rescheduling;
- binary local persistence under app files and backup/restore excluding cache;
- unit tests covering deadline transitions, done-late behavior, recurrence generation, version preservation, journal events, statistics, pause periods, DND logic, battery mapping, and backup validation.

Container validation performed:

- rebuilt the project with `python3 parse.py 17_05_46.md`;
- compiled pure domain Kotlin files with `kotlinc`;
- ran a smoke test against the compiled domain jar.

Not performed in this container:

- full Android Gradle build, because the reconstructed project does not include `gradlew`/`gradle-wrapper.jar` and the container does not provide an Android SDK or Gradle binary.

Open the project in Android Studio and run:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

If Android Studio creates or restores the Gradle wrapper, commit `gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.jar` for repeatable CLI builds.
