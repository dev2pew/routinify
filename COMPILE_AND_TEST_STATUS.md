# Compile and test status

## Container result

The provided `gradlew` and `gradlew.bat` files were merged into the project, but the Gradle wrapper is still incomplete because `gradle/wrapper/gradle-wrapper.jar` is missing.

Running:

```bash
./gradlew --version
```

fails with:

```text
Error: Unable to access jarfile gradle/wrapper/gradle-wrapper.jar
```

This container also does not include an Android SDK or a system `gradle` binary, so a full Android build cannot be executed here yet.

## Validation completed

The pure Kotlin domain layer was compiled with `kotlinc`.

The local regression runner was executed successfully:

```bash
./tools/run_domain_regressions.sh
```

Covered regression checks:

1. future pending routine occurrences move to the new routine version after routine edit;
2. completed past occurrence keeps the old routine version;
3. completed task records keep the old task version after task edit;
4. duplicate task completion is blocked until reopen;
5. missing subtask IDs are rejected;
6. nested required subtasks block parent completion until resolved;
7. late completion after missed state preserves missed timestamp;
8. invalid exact and relative deadline values are rejected;
9. backup validation rejects broken occurrence version references;
10. healthy backup with completion records validates;
11. status correction creates an audit entry and changes statistics.

## Added/updated project tests

Additional JUnit regression tests were added in:

```text
app/src/test/java/cyou/lucky/routinify/RoutinifyRegressionTest.kt
```

The existing domain tests remain in:

```text
app/src/test/java/cyou/lucky/routinify/RoutinifyEngineTest.kt
```

A Gradle-independent smoke/regression runner was added in:

```text
tools/DomainRegressionRunner.kt
tools/run_domain_regressions.sh
```

## Full Android validation command once wrapper is complete

After adding the official missing wrapper jar at `gradle/wrapper/gradle-wrapper.jar`, run:

```bash
./gradlew clean testDebugUnitTest assembleDebug
```

On Windows PowerShell:

```powershell
.\gradlew.bat clean testDebugUnitTest assembleDebug
```
