# AGENTS

Agent-specific rules guidebook for this Android, Kotlin, Jetpack Compose project.

## SCOPE

- This repository targets modern Android development with Kotlin, Jetpack Compose, Material 3, and Gradle Kotlin DSL;
- Stay compatible with the current project baseline in `settings.gradle.kts`, root `build.gradle.kts`, module `build.gradle.kts`, and `gradle/libs.versions.toml`;
- Prefer small, typed, test-backed refactors over broad speculative rewrites;
- Reuse existing architecture, modules, components, resources, and test helpers before introducing new layers or libraries;
- Treat user experience, accessibility, performance, battery usage, privacy, and data integrity as correctness concerns.

## CORE RULES

- Keep user-facing copy in Android resources under `res/values/strings.xml` and localized `res/values-*/strings.xml` files;
- In Compose, read user-facing strings through `stringResource(...)`, `pluralStringResource(...)`, or resource-backed helpers instead of hardcoded text;
- Use inline fallback text only for debug-only tooling, temporary previews, or unavoidable defensive error paths;
- Route small persistent settings through DataStore or the existing settings repository; do not add ad-hoc SharedPreferences usage;
- Invalid settings, corrupt local records, failed migrations, denied permissions, and unavailable platform services must not crash startup. Fall back safely and show recoverable UI;
- Preserve Gradle, Kotlin, Android Lint, Detekt/Ktlint, and Compose compiler cleanliness under the repo's standard check scripts or Gradle tasks;
- Fix warnings instead of suppressing them unless there is a documented compatibility reason;
- Prefer shared helpers over repeated logic, especially in validation, date/time handling, formatting, navigation arguments, permission handling, persistence mapping, and notification scheduling;
- Keep feature UI, domain logic, data sources, platform services, and test fakes separated where the existing architecture allows it;
- Do not let Composables directly call DAOs, Retrofit services, file APIs, WorkManager, AlarmManager, NotificationManager, or DataStore;
- Reuse existing code and helpers before adding new logic; do not reinvent the wheel;
- Preserve compatibility across phones, tablets, foldables, desktop windowing, split-screen, dark theme, dynamic color, font scaling, and different locales;
- Treat performance as a correctness concern in startup, Compose lists, database queries, notification scheduling, synchronization, and statistics paths;
- Avoid changes that add eager startup work, repeated full-list scans on recomposition, unnecessary background work, or unbounded database/file operations;
- Match the existing codebase style for structure, naming, localization, state modeling, previews, and user-facing tone when adding or changing code.

## ARCHITECTURE RULES

- Follow Android's recommended architecture: UI layer, optional domain layer, and data layer;
- Keep Activities, Services, BroadcastReceivers, and Application classes thin. They coordinate dependencies and platform entry points; they are not sources of truth;
- Use ViewModels or dedicated screen state holders for screen-level state and business coordination;
- Expose immutable `StateFlow`, `Flow`, or immutable state objects from ViewModels and repositories; keep mutable streams private;
- Use unidirectional data flow: state flows down, events flow up through explicit callbacks;
- Add a domain/use-case layer only when business logic is complex, reused, or needs isolated tests;
- Keep repositories as the public API for app data and business rules. Do not expose database entities, DTOs, cursors, or raw persistence details to UI;
- Prefer local-first behavior when data must survive restarts. Room should be the structured source of truth; DataStore should be limited to small preferences or typed settings;
- Use stable identifiers for persisted domain objects and navigation arguments;
- Do not pass complex objects through navigation. Pass IDs or primitive route arguments and reload state through the appropriate repository;
- If Hilt is already used, use constructor injection, `@HiltViewModel`, and scoped bindings consistently. Do not add manual service locators alongside Hilt;
- If Hilt is not used, follow the existing dependency wiring style instead of introducing a DI framework for a small isolated change.

## COMPOSE UI RULES

- Keep screen Composables stateless where practical. Pass renderable state and event callbacks explicitly;
- Every reusable Composable should accept `modifier: Modifier = Modifier` as the first optional parameter and apply it to the root meaningful node;
- Composable bodies must be fast, deterministic, and free of uncontrolled side effects;
- Use `LaunchedEffect`, `DisposableEffect`, `SideEffect`, `produceState`, and `rememberUpdatedState` deliberately for lifecycle-bound side effects;
- Do not start database writes, network calls, permission requests, navigation, analytics, or notification scheduling directly in the body of a Composable;
- Hoist state to the lowest common owner. Use `rememberSaveable` for transient UI state that must survive configuration changes, and ViewModel state for business state;
- Collect flows with lifecycle awareness, normally `collectAsStateWithLifecycle()`;
- Prefer Material 3 components for buttons, text fields, cards, top bars, sheets, dialogs, navigation, progress indicators, and menus;
- Use semantic Material color, typography, and shape roles from `MaterialTheme`. Do not hardcode arbitrary feature colors unless they are theme tokens;
- Provide meaningful `contentDescription` for actionable icons and images. Use `null` only for decorative visuals;
- Preserve minimum 48 dp touch targets for interactive elements;
- Use semantics to expose meaning, roles, state descriptions, and merged descriptions for custom components;
- Do not rely on color alone to communicate status. Pair color with text, iconography, or state descriptions;
- Provide stable keys and content types for lazy lists and grids that can insert, remove, filter, reorder, or animate rows;
- Avoid sorting, filtering, formatting, allocation-heavy mapping, or database-backed work inside lazy item lambdas or frequently recomposed Composables;
- Use `remember`, `derivedStateOf`, immutable UI models, and phase-aware modifiers to reduce unnecessary recomposition;
- Add previews for new reusable components and important screen states using fake deterministic data;
- Previews must not use real repositories, network clients, databases, platform permission requests, or file I/O.

## LOCALIZATION AND RESOURCES

- Treat `res/values/strings.xml` as the source of truth for user-facing strings;
- Add or update localized `values-*/strings.xml` files when the project already maintains those locales;
- Use plural resources for counts and format arguments for variable text;
- Keep long help text, onboarding copy, error copy, and notification text resource-backed;
- Do not concatenate localized UI strings in Kotlin when placeholders or plural resources can express the phrase correctly;
- Use resource-backed labels for permissions, activities, services, receivers, shortcuts, widgets, notifications, and settings entries;
- Store reusable dimensions, icons, XML backup rules, themes, and platform-facing resources in the Android resource system when they are consumed by platform APIs;
- Do not put secrets, environment-specific values, or private endpoints in resources.

## DATA, PERSISTENCE, AND MIGRATION RULES

- Use Room for structured local data that needs queries, relations, transactions, migrations, or referential integrity;
- Use `Flow` for observable Room queries and `suspend` DAO functions for one-shot database operations;
- Keep database entities local to the data/database layer and map them to domain models before they reach UI;
- Use explicit transactions for multi-table writes that must remain consistent;
- Add a deterministic migration for every schema change. Do not use destructive migrations in production builds unless the data is disposable and documented;
- Write tests for migrations, relationship integrity, restore/import behavior, and historical records that must survive edits;
- Use DataStore for preferences and typed settings. Keep DataStore as a singleton and access it through a repository or data source;
- Never block the main thread with database, DataStore, file, JSON, crypto, or network operations;
- Inject dispatchers for blocking or CPU-heavy work. Suspend functions in data/domain layers must be main-safe;
- Use `java.time` APIs on supported minSdk levels or the project's established date/time abstraction. Keep time zone and clock handling deterministic in tests;
- If the app stores historical or audit data, never silently rewrite history. Add append-only records, versions, or correction records according to the domain model;
- Validate imported backups before mutating existing data. Prefer transactions and rollback-safe restore paths;
- Exclude cache, temporary files, and sensitive data from backup/export unless explicitly required and protected.

## BACKGROUND WORK, ALARMS, AND NOTIFICATION RULES

- Use WorkManager for persistent, deferrable work that should survive process death or device restart;
- Do not use WorkManager for immediate UI actions, exact reminder delivery, continuous polling, or work that can be handled by a repository call;
- Use AlarmManager exact alarms only when a user-facing requirement needs precise timing, such as an exact reminder. Check exact-alarm capability before scheduling;
- Avoid duplicate notification scheduling. Use stable IDs, unique work names, or deterministic request codes;
- Request `POST_NOTIFICATIONS` only when notifications are actually needed and handle denial gracefully;
- Create notification channels with stable IDs and user-readable resource-backed names/descriptions;
- Respect quiet hours, Do Not Disturb expectations, pause periods, and user notification preferences;
- Record important notification scheduling, delivery, dismissal, and rescheduling actions when the domain requires auditability;
- Reschedule necessary alarms or work after reboot only through explicit, minimal receivers;
- Keep receivers small. They should delegate to schedulers or workers and return quickly;
- Do not keep long-running background work alive without a user-visible reason and correct foreground service type;
- Ask for battery optimization exemptions only when the feature genuinely needs reliable delivery, and provide safe fallbacks for OEM-specific behavior.

## PERMISSIONS, PRIVACY, AND SECURITY RULES

- Request the minimum permissions needed for the feature and only at the point where the user understands why they are needed;
- Handle permission denial, permanent denial, partial grants, and revoked permissions without trapping the user;
- Do not declare exported activities, services, receivers, or providers unless external access is required. Use explicit permissions or signature-level protections where appropriate;
- Use immutable `PendingIntent`s by default. Use mutable only when platform behavior requires it and document why;
- Do not hardcode API keys, tokens, signing material, private URLs, encryption keys, or privileged credentials in source, resources, tests, or sample data;
- Use Android Keystore or the project's existing crypto abstraction for device-side key material when local encryption is required;
- Do not bypass TLS validation, trust all certificates, allow all hostnames, or ship debug trust anchors in release builds;
- Keep cleartext traffic disabled unless a debug-only network security config explicitly allows a local development endpoint;
- Define Auto Backup and Data Extraction rules deliberately. Exclude secrets, auth tokens, caches, and sensitive files that should not migrate;
- Sanitize logs. Do not log tokens, passwords, personally sensitive content, precise locations, backup payloads, or private user records;
- Treat clipboard, screenshots, deep links, intents, exported components, and file sharing as privacy-sensitive surfaces.

## GRADLE AND DEPENDENCY RULES

- Keep plugin and library versions centralized in `gradle/libs.versions.toml`;
- Use the Compose BOM for Compose artifacts. Do not manually pin Compose artifact versions unless the project deliberately opts out for a specific artifact;
- Do not update AGP, Kotlin, Gradle, compileSdk, targetSdk, Compose BOM, Room, Hilt, Navigation, or WorkManager versions as a drive-by change;
- Prefer KSP over kapt for supported annotation processors;
- Do not add new dependencies when the standard library, Jetpack, existing project dependencies, or small local helpers are sufficient;
- Keep debug-only tooling in `debugImplementation` and test-only libraries in the correct test configuration;
- Do not commit local SDK paths, machine-specific Gradle properties, generated wrapper downloads, build outputs, or IDE caches;
- If a dependency is added, explain why it is necessary and add only the narrowest artifact needed;
- Keep release build settings, minification, resource shrinking, signing, and packaging changes explicit and reviewable.

## TESTING RULES

- Add or update unit tests for every behavioral change;
- Use deterministic fake clocks, fake repositories, fake dispatchers, fake schedulers, and fake permission states where behavior depends on time or platform state;
- Use coroutine test APIs with a controlled test dispatcher. Do not rely on real delays, real time, uncontrolled dispatchers, or shared global state;
- Test ViewModels, repositories, use cases, reducers, validators, mappers, schedulers, backup validators, and migration logic with local JVM tests where possible;
- Test Room DAOs, migrations, and transaction behavior with Android or Robolectric tests according to project conventions;
- Compose UI tests should assert behavior through semantics: visible text, content descriptions, roles, state descriptions, and stable test tags only when user-visible semantics are insufficient;
- Tests should assert localized text through resources or resource-backed helpers instead of hardcoded copies when the value comes from `strings.xml`;
- Keep tests sandboxed. Prefer repo-local build/test artifacts over OS temp directories when the environment may restrict temp access;
- Add regression tests for every fixed crash, permission edge case, invalid input path, migration issue, notification duplication issue, and historical data integrity bug;
- For task/routine or audit-heavy apps, tests must cover version preservation, late completion, pause periods, status corrections, restore validation, duplicate scheduling prevention, and parent completion blocked by required subtasks;
- Run the repo's standard verification before finishing. Prefer, in order of availability:
  - `./gradlew testDebugUnitTest`;
  - `./gradlew lintDebug`;
  - `./gradlew assembleDebug`;
  - `./gradlew connectedDebugAndroidTest` when a device/emulator is available;
  - project-specific wrappers under `scripts/` if the repo provides them;
- If the full Android build cannot run in the environment, run the deepest available subset and clearly state what could not be executed and why.

## EDITING RULES

- Use ASCII unless the file already requires other characters or the change is localization content;
- Keep comments sparse and only where they clarify non-obvious behavior, platform quirks, migrations, or safety constraints;
- Do not hardcode configuration values across modules when a typed setting, BuildConfig field, resource, manifest placeholder, or version catalog entry already exists;
- If a new customization knob is introduced, document it in the appropriate README, sample config, settings screen, or developer guide;
- Avoid large file moves, module splits, dependency swaps, theme rewrites, navigation rewrites, or database resets unless the task explicitly requires them;
- Keep public APIs small and stable. Prefer internal visibility for implementation details;
- Keep naming domain-specific and explicit: `TaskOccurrence`, `RoutineVersion`, `NotificationPolicy`, `BackupValidator`, not vague names like `Manager`, `Helper`, or `Util` unless they match existing style;
- Remove dead code, unused imports, stale previews, and obsolete tests introduced by the change;
- If a change affects contributor or agent workflow, update this file.

## PROJECT HABITS

- `app/src/main/java` or `app/src/main/kotlin` is the source of truth for app code in simple projects;
- In modular projects, keep reusable models, persistence, repositories, design system, and common utilities under `core/*`, and feature UI under `feature/*` according to existing conventions;
- `app/src/main/res` owns user-facing Android resources, themes, icons, backup rules, XML metadata, and platform labels;
- `app/src/test` should remain fast and unit-focused;
- `app/src/androidTest` should cover Android framework, Room migration, and Compose integration behavior that cannot be tested locally;
- `gradle/libs.versions.toml` centralizes dependency versions and plugin versions;
- `local.properties` is machine-local and must not be used as project configuration;
- Scripts under `scripts/` should resolve the repository root from their own location so they keep working when launched from outside the root;
- Maintenance helpers under `scripts/` should prompt before destructive git actions, clean up script-owned temporary files, and reject obvious no-op destructive operations;
- `README.md` should stay aligned with user-visible capabilities, permissions, setup steps, build/test commands, backup behavior, and known platform limitations;
- Keep this guide aligned with the real project architecture. Do not let it become aspirational documentation that contradicts the codebase.

## REFERENCE MAP

- Android architecture: <https://developer.android.com/topic/architecture>;
- Architecture recommendations: <https://developer.android.com/topic/architecture/recommendations>;
- UI layer: <https://developer.android.com/topic/architecture/ui-layer>;
- Data layer: <https://developer.android.com/topic/architecture/data-layer>;
- Domain layer: <https://developer.android.com/topic/architecture/domain-layer>;
- ViewModel: <https://developer.android.com/topic/libraries/architecture/viewmodel>;
- Jetpack Compose: <https://developer.android.com/develop/ui/compose>;
- Compose state hoisting: <https://developer.android.com/develop/ui/compose/state-hoisting>;
- Compose side effects: <https://developer.android.com/develop/ui/compose/side-effects>;
- Compose performance: <https://developer.android.com/develop/ui/compose/performance/bestpractices>;
- Compose lazy lists: <https://developer.android.com/develop/ui/compose/lists>;
- Compose accessibility semantics: <https://developer.android.com/develop/ui/compose/accessibility/semantics>;
- Compose testing: <https://developer.android.com/develop/ui/compose/testing>;
- Compose resources: <https://developer.android.com/develop/ui/compose/resources>;
- Localization: <https://developer.android.com/guide/topics/resources/localization>;
- DataStore: <https://developer.android.com/topic/libraries/architecture/datastore>;
- Offline-first data: <https://developer.android.com/topic/architecture/data-layer/offline-first>;
- WorkManager: <https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work>;
- Alarms: <https://developer.android.com/develop/background-work/services/alarms>;
- Notification permission: <https://developer.android.com/develop/ui/compose/notifications/notification-permission>;
- Backup best practices: <https://developer.android.com/privacy-and-security/risks/backup-best-practices>;
- Auto Backup: <https://developer.android.com/identity/data/autobackup>.
