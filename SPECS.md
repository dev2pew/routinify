# Routinify Specification

## Prompt

Complete the objective while adhering to `AGENTS.md`, `README.md`, this `SPECS.md`, and the existing project architecture.

## Objective

Analyze the existing application and update it according to this specification. The work should improve UI, UX, project conventions, core task/routine concepts, tests, accessibility, persistence integrity, notification behavior, and long-term maintainability.

When project structure, feature behavior, public conventions, routes, or test strategy change, update the relevant markdown documents in the same change set.

## Product Summary

Routinify is a lightweight local-first Android application for one-time task planning, recurring routine tracking, local notifications, journaling, historical auditability, and habit statistics.

The app must support:

1. one-time tasks;
2. recurring routines;
3. nested subtasks;
4. local notifications;
5. deadlines and late completion tracking;
6. integrated documentation and help pages;
7. first-launch onboarding;
8. dashboard summaries;
9. detailed statistics and insights;
10. full historical journal / audit log;
11. task and routine immutable versioning;
12. backup and restore of app data;
13. pause periods for routines;
14. accessibility-aware UI and motion behavior;
15. flexible recurring schedules.

## Product Qualities

### Lightweight

The app must remain lightweight.

Requirements:

* low battery usage;
* efficient persistent storage;
* minimal background work;
* no unnecessary polling;
* no repeated full-data scans from UI code;
* no heavy work inside Compose recomposition paths;
* no network dependency for core app behavior;
* notification scheduling must be deduplicated and bounded.

### Intuitive

The app must be easy to understand and difficult to misuse.

Requirements:

* clear navigation flow;
* helpful empty states;
* clear status labels;
* clear destructive action confirmations;
* compact interactions for common actions;
* obvious recovery paths when the user makes a mistake;
* validation messages that explain what happened and how to fix it.

### Extensible

The app must be designed for future iteration without large rewrites.

Requirements:

* theming support;
* immutable versioning for historical correctness;
* import and export support;
* stable identifiers for cross-references;
* domain logic separated from UI;
* testable clocks, repositories, schedulers, and statistics logic;
* project conventions documented in `AGENTS.md`, `README.md`, and this file.

### Accessible

The application must respect Android system accessibility behavior.

Requirements:

* support screen readers through meaningful semantics and content descriptions;
* support scalable text and large font settings;
* do not rely on color alone to communicate state;
* respect reduced-motion / disabled-animation system settings where practical;
* maintain minimum touch targets for interactive controls;
* keep focus order predictable;
* avoid custom controls that lose Material accessibility behavior unless equivalent semantics are provided;
* test important flows with Compose semantics where possible.

## Core Concepts

### Task

A Task is a standalone one-time item scheduled by the user.

A Task is an event-like item. It is scheduled for a specific date and optional time. It is not recurring.

Example:

```md
name: meetup with friend
desc: go to play in computer cafe and more
date: 2026-04-03
time: 19:00
subtasks:
  - computer cafe
  - KFC
  - bowling
```

Required fields:

```md
1. id; (!)
2. name; (!)
3. description;
4. date; (!)
5. time;
6. subtasks;
7. deadlinePolicy;
8. notificationPolicy;
9. status;
10. createdAt;
11. updatedAt.
```

Rules:

* A Task is not recurring;
* A Task may contain nested subtasks;
* Subtasks may contain:

  * id; (!)
  * name; (!)
  * description;
  * child subtasks;
  * status;
  * required flag.
* Subtasks must not have their own recurrence;
* A Task cannot be marked as completed while any required subtask is still pending;
* A Task is automatically eligible to be marked as done when all required subtasks are done or otherwise resolved according to the allowed completion rules;
* Subtasks may be marked as:

  * pending;
  * done;
  * skipped;
  * missed;
  * dismissed.
* All subtask status changes must be recorded in the journal;
* Editing a Task after historical actions exist must create a new version rather than rewriting old historical records;
* Deleting a Task with history should archive or soft-delete it unless explicit destructive removal is supported with confirmation.

### Routine

A Routine is a recurring item made of one or more task-like steps and subtasks.

A Routine is a reusable definition. The actual scheduled instances are Routine Occurrences. Users complete or miss occurrences, not the routine definition itself.

Example:

```md
name: do laundry
desc: wash up my clothes
startDate: 2026-04-02
time: 21:30
subtasks:
  - load clothes
  - enable washing machine
  - hang clothes
  - iron clothes
  - sort clothes
```

Required fields:

```md
1. id; (!)
2. name; (!)
3. description;
4. recurrenceRule; (!)
5. startDate; (!)
6. time;
7. subtasks; (!)
8. deadlinePolicy;
9. notificationPolicy;
10. status;
11. createdAt;
12. updatedAt.
```

Rules:

* A Routine must contain at least one task-like step or subtask;
* A Routine definition is not directly completed;
* Every scheduled Routine occurrence must be stored separately;
* Completing or missing a Routine occurrence must not modify the Routine definition;
* Editing a Routine must create a new version;
* Past occurrences must keep references to the exact Routine version used at that time;
* Future uncompleted occurrences may be regenerated or migrated according to the current recurrence policy, but completed / missed / corrected historical occurrences must remain stable;
* Routine occurrences cannot be completed while required subtasks are still pending;
* Routine occurrence subtasks inherit from the routine version snapshot and must not mutate the routine template;
* Paused routines must not generate missed records by default.

### Routine Occurrence

A Routine Occurrence is one scheduled instance of a Routine.

Required fields:

```md
1. id; (!)
2. routineId; (!)
3. routineVersionId; (!)
4. scheduledDate; (!)
5. scheduledTime;
6. deadlineAt;
7. status;
8. subtaskStates;
9. generatedAt;
10. missedAt;
11. completedAt;
12. updatedAt.
```

Rules:

* Occurrences must reference the exact routine version that produced them;
* Occurrences must preserve their own subtask state;
* Occurrence state changes must create journal entries;
* Occurrence status correction must create a journal entry;
* Occurrences generated for paused days must either not be generated or must be marked as paused, depending on implementation, but must not count as missed by default.

### Subtasks

Subtasks are nested actionable steps under a Task or Routine Occurrence.

Rules:

* Subtasks can be nested;
* Subtasks cannot recur independently;
* Subtasks should support a required flag;
* Required pending subtasks block parent completion;
* Non-required skipped or dismissed subtasks may allow parent completion;
* Subtask state changes must be recorded in the journal;
* Resetting a subtask back to pending must be recorded in the journal;
* The same interaction model should be used for task subtasks, routine current occurrence subtasks, and routine history occurrence subtasks.

## Recurrence

Routines must support flexible recurring schedules.

Supported recurrence modes:

```md
1. daily;
2. weekly;
3. monthly;
4. custom weekly;
5. custom monthly.
```

Custom weekly requirements:

* user can choose one or more weekdays;
* recurrence generation must handle week boundaries deterministically;
* duplicate occurrences must not be generated for the same routine/version/date/time.

Custom monthly requirements:

* user can choose a day of month;
* recurrence generation must handle months with fewer days;
* leap day behavior must be explicit and deterministic;
* impossible dates must not crash generation.

Recommended monthly overflow policy:

* If the selected day does not exist in a month, schedule on the last valid day of that month, unless a future setting introduces a skip-month option.

Rules:

* Recurrence rules must be validated before save;
* Impossible recurrence rules must show a clear validation message;
* Recurrence generation must use deterministic clock/date providers in tests;
* Editing recurrence creates a new routine version;
* Historical occurrences keep their original version reference.

## Deadlines

Tasks and Routine Occurrences must support customizable deadline behavior.

Supported deadline modes:

```md
1. disabled;
2. exact date/time;
3. relative duration after scheduled time;
4. manually extended by user.
```

Rules:

* If the deadline passes, the item becomes missed;
* The user must still be able to complete a missed item later;
* Late completion must be recorded as `done late`;
* Store scheduled time, deadline time, missed time, and actual completion time;
* If required subtasks are still pending, the parent item must not be marked completed;
* Users may extend the deadline when a real-life step takes longer, such as waiting for clothes to dry;
* Deadline extension must be recorded in the journal;
* Apply a reasonable maximum deadline limit, for example days or months, not years;
* Prevent invalid values such as negative durations, impossible dates, or unrealistic long deadlines;
* Deadline logic must not depend directly on the real system clock.

## Status Model

### Parent Item Statuses

Tasks and Routine Occurrences may use the following statuses:

```md
1. pending;
2. done;
3. done_late;
4. done_partially;
5. missed;
6. skipped;
7. dismissed;
8. paused;
9. archived;
10. deleted.
```

Rules:

* `done_late` is used when an item was missed or completed after its deadline;
* `done_partially` is used when all required subtasks resolve but one or more subtasks were skipped or dismissed;
* `missed` does not permanently block completion;
* reopening an item must be recorded;
* marking an item undone must be recorded;
* marking an item done again must be recorded;
* status correction must not silently replace historical state.

### Subtask Statuses

Subtasks may use the following statuses:

```md
1. pending;
2. done;
3. skipped;
4. missed;
5. dismissed.
```

Rules:

* Pending required subtasks block parent completion;
* Done subtasks count toward completion;
* Skipped and dismissed subtasks should be visible in statistics;
* Missed subtasks should be visible in statistics and journal history;
* Resetting a subtask to pending is allowed and must be journaled.

## Versioning

Tasks and Routines must use immutable versioning similar to Git-style history.

Requirements:

* Every meaningful edit creates a new version;
* Historical records must reference the exact version active at the time;
* Editing a Task or Routine must not rewrite old records;
* Statistics must remain correct after edits;
* Each version must store:

  * version id;
  * parent version id;
  * entity id;
  * version number;
  * snapshot data;
  * createdAt;
  * change reason if available.

Example:

* User completes Routine version 1 on `2026-04-02`;
* User edits the Routine on `2026-04-03`;
* Future occurrences reference version 2;
* The `2026-04-02` record still references version 1;
* Statistics include both versions without corrupting history.

Rules:

* Version snapshots must contain enough data to render historical records even if the live definition changes;
* Completion records must reference version ids;
* Journal entries should reference version ids when relevant;
* Backup validation must check version references.

## Journal and Audit History$1## Item Actions, History, Occurrences, and Properties

Each Task and Routine should expose item-specific management actions instead of forcing the user to search global history screens.

Requirements:

* Each Task card/detail view should provide access to:

  * History;
  * Properties;
  * Version history where applicable.
* Each Routine card/detail view should provide access to:

  * Current occurrence;
  * Occurrences;
  * History;
  * Properties;
  * Version history where applicable.
* The interaction model may use icon-only action buttons, overflow menus, or a compact action row, but accessibility labels must remain available;
* Item-specific History should show journal entries related to that item only;
* Item-specific Occurrences should show routine occurrences related to that routine only;
* Properties should show stable metadata such as ids, created/updated timestamps, current version, recurrence rule, deadline policy, notification policy, archived/deleted state, and backup/export identifiers where useful;
* Historical and future occurrence screens must clearly distinguish read-only audit data from editable definition settings.

Design note:

* The intended pattern is similar to item-level management in tools such as KeePassXC: each record can expose its own history/properties/details without making the user inspect a global log first.

## Application Structure

The app should be organized into the following user-facing sections.

### Default Daily Scope

The default app experience should prioritize today’s actionable items.

Rules:

* Dashboard, Tasks, and Routines should show today’s relevant items by default;
* Past and future items should not dominate the default view;
* Past records should be accessible through History, Statistics, or item-specific history menus;
* Future scheduled records should be accessible through explicit Upcoming, Schedule, Calendar, or Occurrences menus;
* Future occurrences should not be edited casually from the default daily view;
* Editing the future should happen through the routine/task definition, recurrence settings, or a clearly labeled specialized occurrence-management flow;
* The UI must make it clear whether the user is editing a definition, today’s occurrence, or a historical/future occurrence.

### Intro

The Intro route handles first-launch onboarding.

Requirements:

* introduce app purpose;
* explain tasks;
* explain routines;
* explain subtasks;
* explain deadlines;
* explain statistics;
* explain notifications;
* explain battery optimization;
* guide the user through the main UI;
* onboarding must be skippable;
* onboarding must support swipe navigation together with explicit back/next actions;
* onboarding layout must respect status bar and bottom navigation / gesture insets;
* onboarding cards should be compact enough to leave breathing room above and below content;
* page indicator dots must be visually aligned and accessible.

### Dashboard

The Dashboard must show:$1### Dashboard Customization

The Dashboard should be customizable.

Requirements:

* Add a top-right overflow / three-dot menu;
* The overflow menu must include `Customize`;
* `Customize` should let users toggle dashboard cards on and off;
* Dashboard card visibility preferences must persist across app restarts;
* Customization should not remove critical navigation or make the app unusable;
* Provide a reset-to-default option if practical.

Candidate cards:

* Today’s Tasks;
* Today’s Routine Occurrences;
* Upcoming Items;
* Missed / Overdue Items;
* Completed;
* Missed;
* Success Rate;
* Streak;
* Recent Journal;
* Quick Actions;
* Productivity Summary;
* Paused Routines.

### Tasks

The Tasks section must allow users to:

* view tasks;
* create tasks;
* edit tasks;
* delete tasks;
* complete tasks;
* reopen tasks;
* manage subtasks.

Subtask interaction requirements:

* Subtask controls should be compact and chip-based;
* Tapping a subtask chip should open an action menu;
* Pending subtasks should expose `done`, `skip`, and `dismiss`;
* Non-pending subtasks should expose `mark pending`;
* Long-pressing a non-pending subtask chip should reset it back to pending;
* The same chip interaction model should be used consistently for tasks, routine current occurrences, and routine history occurrences.

TODO:

* Finalize redesigned Tasks screen layout;
* Define empty state copy;
* Define edit/delete confirmation copy;
* Define filter and sort behavior;
* Decide whether completed tasks remain in the default list or move to a completed/history section.

### Routines

The Routines section must allow users to:

* view routines;
* create routines;
* edit routines;
* pause routines;
* act on the current occurrence directly from the routine card without mutating the routine definition itself;
* inspect routine history;
* view generated occurrences;
* view version history where appropriate.

Interaction requirements:

* Routine cards should surface the current actionable occurrence using this priority:

  * today’s pending or missed occurrence;
  * otherwise the nearest upcoming pending occurrence as read-only/preview unless opened through an explicit Upcoming/Occurrences flow;
  * otherwise none.
* Routine definition subtasks are templates and must not be directly toggled from the routine card;
* Routine history should default to chronological ascending order;
* Routine history should allow reversing the order in-place;
* Routine history should jump to today when the dialog opens when such an occurrence exists;
* The app may generate missing near-future occurrences automatically as an internal detail instead of exposing a manual generate action in the primary UI;
* Future occurrences should be visible through a specialized Upcoming/Occurrences menu rather than being freely editable in the default routine card;
* If the app allows editing one future occurrence, the UI must use an explicit confirmation and must explain that the change affects only that occurrence, not the routine definition;
* Prefer editing the routine definition/recurrence rule over editing generated future occurrences directly.

TODO:

* Finalize redesigned Routines screen layout;
* Finalize flexible recurrence UI;
* Add custom weekly weekday selector design;
* Add custom monthly day selector design;
* Define leap-day and short-month UX copy;
* Define paused-routine visual state.

### Statistics

The Statistics section must show historical Tasks and Routine occurrences with their statuses.

Users must be able to:

* view past completions;
* view missed items;
* view done-late items;
* inspect when an item was completed;
* inspect when it was missed;
* inspect when it was marked undone;
* inspect when it was marked done again;
* edit status when correction is needed;
* view journal history for any record.

Status correction must create a new journal entry instead of silently replacing history.

Presentation requirements:

* The statistics screen should not be text-only;
* Include lightweight visual summaries such as charts, bars, heatmaps, or similar infographics derived from existing historical source data;
* Keep the journal and version-history sections below the visual summary so the screen remains auditable;
* Include interactive filters by date, status, task, routine, and version where practical.

TODO:

* Finalize statistics visual hierarchy;
* Define which chart types are required for first release;
* Define lightweight implementation that does not add a heavy charting dependency unless necessary.

### Settings

The Settings section must include:

* help/documentation entry;
* battery optimization status and action;
* DND settings action;
* backup action;
* restore action;
* theme preferences if implemented;
* quiet hours if implemented;
* notification preferences;
* app version and diagnostic information where useful.

TODO:

* Finalize Settings screen layout;
* Finalize exact backup/restore copy;
* Finalize diagnostics/debug export policy.

## Navigation Model

Use a simple navigation model unless the application grows enough to justify a separate management context.

Decision:

* Dismiss the earlier mandatory `General` / `Manage` sidebar split for now;
* Do not add a separate context layer only for theoretical organization;
* Keep day-to-day navigation simple and predictable;
* Use item-specific History, Occurrences, Properties, and Settings entries instead of a large management sidebar;
* On larger screens, adaptive navigation may use `NavigationSuiteScaffold` behavior, but it should not introduce a different conceptual model from the compact phone UI.

Reasoning:

* A separate `General` / `Manage` split would likely add UX and implementation complexity before the product has enough screens to justify it;
* The same goal can be achieved with clearer item-level actions and Settings/History routes;
* The app should prefer intuitive daily use over administrative categorization.

Required top-level destinations:

```md
1. Dashboard;
2. Tasks;
3. Routines;
4. Statistics;
5. Settings.
```

Supporting destinations:

```md
1. Intro;
2. Help;
3. Task History;
4. Task Properties;
5. Routine History;
6. Routine Occurrences;
7. Routine Properties;
8. Backup and Restore;
9. Dashboard Customization.
```

TODO:

* Decide whether `Library` is still needed later as a management route;
* If introduced, `Library` must solve a concrete UX problem and not duplicate Tasks/Routines screens.

## Statistics and Insights

Implement useful and engaging statistics.

Include:

```md
1. total completed;
2. total missed;
3. done-on-time count;
4. done-late count;
5. skipped count;
6. dismissed count;
7. success rate;
8. failure rate;
9. current streak;
10. longest streak;
11. completion history by date;
12. progress per task;
13. progress per routine;
14. most productive days;
15. least productive days;
16. most productive hours;
17. least productive hours;
18. weekly consistency;
19. monthly consistency;
20. yearly overview;
21. heat map by day;
22. heat map by hour;
23. best routine;
24. most missed routine;
25. most delayed task;
26. average completion delay;
27. average completion time;
28. completion trend;
29. routine stability after edits;
30. paused days count.
```

Visuals should include, where practical:

* daily heat maps;
* monthly calendar view;
* yearly contribution-style grid;
* success-rate charts;
* streak cards;
* timeline view;
* status distribution chart;
* routine/task comparison cards;
* interactive filters by date, status, task, routine, and version.

Rules:

* Statistics must be computed from historical records and journal data;
* Do not use derived statistics as the only source of truth;
* Editing a Routine must not rewrite previous statistics;
* Paused days should not count as missed unless explicitly marked missed;
* Status corrections must be reflected through journal-based recalculation;
* Statistics code must be deterministic and testable with fake clocks and fake repositories.

## Onboarding and Help

The app must include integrated documentation and help pages.

First launch flow:

* introduce the app purpose;
* explain Tasks;
* explain Routines;
* explain subtasks;
* explain deadlines;
* explain statistics;
* explain notifications;
* explain battery optimization;
* guide the user through the main UI.

Rules:

* Onboarding must be skippable;
* Onboarding must support swipe navigation together with explicit back/next actions;
* Onboarding layout must respect status bar and bottom navigation / gesture insets;
* Help pages must remain accessible later from Settings or another suitable location;
* Use short practical explanations, not long documentation walls;
* Help content should be user-facing and should not expose implementation jargon unless it helps troubleshooting.

## Battery Optimization

During launch, the app must ask the user to disable battery optimization for reliable notifications.

Updated dialog options:

```md
1. Accept;
2. Decline.
```

Behavior:

* `Accept` opens the system battery optimization exemption dialog directly for the current app where supported;
* `Decline` suppresses the prompt and replaces the old `Do not show again` behavior;
* After decline, show a short notice explaining that the user can manage this later in Settings;
* The user must still be able to manage this later from Settings.

Settings screen must show battery optimization status:

```md
1. red card:
   - optimization is enabled and may block notifications;

2. yellow card:
   - optimization is balanced, optimized, restricted, or uncertain;

3. green card:
   - optimization is disabled or unrestricted for this app.
```

Rules:

* Do not mislead the user if exact status cannot be detected on a device;
* Use safe fallbacks for different Android versions and OEM behavior;
* Avoid excessive background work regardless of optimization state;
* Battery optimization state mapping must be unit tested.

## Do Not Disturb

The app must support Do Not Disturb awareness.

Requirements:

* Redirect the user to system Do Not Disturb settings when configuration is needed;
* Prefer the regular user-facing DND configuration screen over the app-access management screen;
* If the preferred DND settings screen is unavailable on a device, fall back safely without sending the user to the wrong settings page;
* Respect the app’s own quiet hours if implemented;
* Suppress non-critical notifications during configured quiet periods;
* Do not request unnecessary permissions;
* Notification categories/channels must be implemented correctly for Android notification behavior.

TODO:

* Decide whether the app needs notification policy access or only a settings shortcut;
* Define quiet-hours behavior;
* Define which notifications are critical versus non-critical.

## Pause Period

The user must be able to pause routines during vacations, trips, or other breaks.

Pause fields:

```md
1. start date; (!)
2. end date; (!)
3. affected routines; (!)
4. reason.
```

Rules:

* Paused routines must not generate missed records by default;
* Paused days must be visible in statistics;
* Pause and resume events must be recorded in the journal;
* Pause periods must be included in backup and restore;
* Pause logic must be tested against recurrence generation and statistics.

## Backup and Restore

The user must be able to backup and restore all app data except cache.

Backup must include:

```md
1. tasks;
2. task versions;
3. routines;
4. routine versions;
5. occurrences;
6. completion records;
7. journal records;
8. settings;
9. notification policies;
10. pause periods.
```

Rules:

* Exclude cache and temporary files;
* Validate backup structure before restore;
* Prevent restore from corrupting existing data;
* Prefer safe import/merge or explicit replace behavior, depending on project conventions;
* Record backup and restore actions in the journal;
* Backup validation must check required fields, ids, cross-references, version references, occurrence references, and journal consistency;
* Invalid backup files must show clear user-facing errors.

TODO:

* Decide whether restore is merge-only, replace-only, or offers both modes;
* Define conflict behavior for duplicate ids;
* Define backup format versioning policy.

## Notifications

Implement local notification support.

Requirements:

* Notify users about upcoming Tasks and Routine occurrences;
* Respect Do Not Disturb behavior;
* Respect Pause Periods;
* Avoid duplicate notifications;
* Reschedule notifications after device restart where supported;
* Keep scheduling efficient and battery-conscious;
* Record notification scheduling and important notification actions in the journal;
* Use notification channels/categories appropriately;
* Request notification permission only when required by Android version and app flow.

Rules:

* Scheduling must be idempotent;
* Notification ids must be stable enough to prevent duplicates;
* Notification scheduling should not scan all historical records unnecessarily;
* Notification tests must cover duplicate prevention, pause periods, DND/quiet hours, and boot rescheduling where supported.

## Foolproofing Requirements

The app must protect users from common mistakes.

Include safeguards for:

* empty required fields;
* invalid dates;
* invalid time values;
* impossible recurrence rules;
* duplicate notification scheduling;
* unrealistic deadlines;
* deleting items with history;
* editing completed historical records;
* restoring invalid backup files;
* completing parent items while subtasks are still pending;
* accidentally losing data.

Rules:

* Use confirmations for destructive actions;
* Prefer soft delete or archived state when historical data exists;
* Show clear messages explaining what happened and how the user can fix it;
* Never crash on invalid persisted or imported data;
* Invalid configuration values should fall back safely.

## Data Requirements

Use persistent local storage for all core data.

Store at minimum:

```md
1. task definitions;
2. task versions;
3. routine definitions;
4. routine versions;
5. scheduled occurrences;
6. completion records;
7. subtask records;
8. journal records;
9. notification settings;
10. pause periods;
11. user settings;
12. backup metadata;
13. statistics source data.
```

Rules:

* Preserve data integrity across edits, deletes, version changes, backup, restore, and app restarts;
* Historical records must remain readable even if the original Task or Routine is edited or deleted;
* Use stable identifiers for cross-referencing;
* Data access should be repository-backed;
* UI should not directly own persistence rules;
* Domain rules should be testable without Android framework dependencies where practical.

## Build Requirements

The project must use modern Android build conventions.

Requirements:

* Kotlin DSL Gradle files;
* Version Catalog for dependency versions;
* Compose BOM for Compose artifacts;
* build caching enabled where safe;
* deterministic local test execution;
* no unnecessary generated files committed;
* no debug-only behavior in release code paths;
* keep warnings actionable.

Recommended Gradle properties:

```properties
org.gradle.caching=true
org.gradle.parallel=true
org.gradle.configuration-cache=true
kotlin.code.style=official
```

Rules:

* Only enable configuration cache if the project and plugins support it safely;
* If a build optimization causes unstable builds, document and disable it;
* Keep build changes small and explain why each new dependency is needed.

## Implementation Guide

Follow the existing project structure and documented conventions.

Requirements:

* keep implementation simple and maintainable;
* avoid unnecessary abstractions;
* use clear domain naming;
* separate UI, domain, persistence, scheduling, and statistics logic where the architecture allows it;
* write self-explanatory code;
* validate user input;
* handle empty states, loading states, and error states;
* avoid crashes on invalid or incomplete data;
* preserve backward compatibility where possible;
* prefer deterministic logic for dates, deadlines, recurrence, and statistics;
* reuse existing helpers and components before adding new ones;
* update markdown docs when behavior or structure changes.

### Compose Requirements

* Add `@Preview` annotations for important screens and reusable components;
* Previews must use deterministic fake state;
* Composables should be stateless where practical;
* State should be hoisted to screen/state holders;
* Avoid heavy work in composable bodies;
* Use Material components unless custom UI is justified;
* Provide accessibility semantics for custom controls;
* Respect system insets.

TODO:

* Audit existing screens and add missing previews;
* Define preview data fixtures;
* Decide whether screenshot tests are needed later.

## UI Requirements

### Shared UI

* Use Material 3 patterns;
* Center-align elements that are visually part of the same control group, such as onboarding dots, icon-label-count rows, compact metric cards, action rows, and toolbar clusters;
* Indicator dots must be centered relative to each other and to their container, not accidentally aligned to the top or baseline of neighboring content;
* Prefer explicit `Alignment.CenterVertically`, `Alignment.CenterHorizontally`, baseline alignment, or equivalent layout primitives where visual grouping depends on alignment;
* Keep cards compact and readable;
* Use semantic color roles, not hardcoded arbitrary colors;
* Support dark theme and dynamic color where practical;
* Respect system font scaling;
* Avoid layout overflow on compact devices;
* Preserve adaptive behavior for tablets, foldables, landscape, and desktop windows.

### Dialogs

Dialogs must be concise and action-focused.

Rules:

* Avoid three-button dialogs unless there is a strong reason;
* Destructive dialogs must explain what will happen;
* Settings redirection dialogs must explain that the user can return to the app after changing settings;
* Dialog buttons must be ordered consistently.

#### Battery Optimization Dialog

Updated behavior:

* show `Accept` and `Decline` only;
* `Decline` means do not show this prompt again;
* after decline, show a notice that battery optimization can be changed later in Settings;
* do not shame or pressure the user.

### Routes

Required routes:

```md
1. Intro;
2. Dashboard;
3. Tasks;
4. Routines;
5. Statistics;
6. Settings;
7. Help;
8. Library / Manage. TODO: finalize route name.
```

TODO:

* Define final route names;
* Define compact navigation behavior;
* Define expanded sidebar behavior;
* Define deep-link policy if needed.

## UX Requirements

### Shared UX

* Keep primary actions visible;
* Keep destructive actions secondary and confirmed;
* Use empty states to teach the next action;
* Use inline validation where possible;
* Preserve user work during configuration changes;
* Make status changes reversible where practical;
* Show snackbars/toasts only for short confirmations;
* Use persistent UI state for meaningful choices like filters/sort where helpful.

### Task UX

* Creating a task should be fast;
* Required fields should be obvious;
* Optional fields should not block quick entry;
* Subtask entry should support simple lists;
* Completing a task with pending required subtasks should explain which subtasks block completion;
* Reopening and correction flows should be explicit.

TODO:

* Finalize quick-create task flow;
* Finalize task detail/edit layout;
* Define whether subtasks can be reordered.

### Routine UX

* Creating a routine should clearly separate definition from occurrence;
* Routine cards must not imply that editing template subtasks changes today’s occurrence unless that is explicitly intended;
* Current occurrence interaction should be available directly from the routine card;
* Flexible recurrence must be understandable without long documentation;
* Pausing routines should be easy and reversible.

TODO:

* Finalize routine creation flow;
* Finalize routine history dialog;
* Finalize custom recurrence selector;
* Finalize pause period UI.

## Human Testing Report

The following report items came from manual review and should guide redesign work.

### Guide

* Read and follow `AGENTS.md`, `README.md`, and `SPECS.md`;
* If the project structure or components change in any way, update markdown documents;
* Keep implementation small and test-backed.

### Check

1. Ensure the app has proper accessibility support;

   This includes screen readers, disabled/reduced animation settings, large font support, touch target sizes, focus order, and non-color-only state.

2. Ensure the app has good performance;

   Avoid unnecessary actions, unnecessary background work, repeated recomputation, and work inside Compose recomposition paths.

3. Ensure tests cover the app fully;

   Include interactions, logic, edge cases, persistence, backup/restore, notification scheduling, and regression scenarios.

4. Create a test suite that can generate sandbox test data;

   Generated data should be passed to application logic functions using fake clocks and fake repositories.

### Suggestions

1. Check the entire project and add `@Preview` annotations where appropriate;
2. Redesign route layouts according to the updated UI/UX requirements;
3. Redesign Intro layout:

   * shrink the card that holds the icon, title, and description;
   * leave visual breathing room above and below;
   * align indicator dots vertically relative to each other.
4. Redesign Battery Optimization dialog:

   * remove the old separate `Decline` behavior;
   * keep `Accept` and renamed `Decline` only;
   * after decline, show a notice that this can be changed later in Settings.
5. Redesign Dashboard:

   * remove `Fast planning` card;
   * move `New routine` next to `New task` near the bottom navigation area;
   * use icons;
   * compact Completed/Missed/Success/Streak cards.

### Issues

1. The user cannot set routines to have flexible recurring schedules.

Required fix:

* Add custom recurrence option;
* In custom weekly mode, let users select weekdays;
* In custom monthly mode, let users select day of month;
* Handle months with different day counts;
* Handle leap day deterministically;
* Add validation and tests.

TODO:

* Complete remaining TASKS screen redesign notes;
* Complete remaining ROUTINES screen redesign notes;
* Complete remaining STATISTICS screen redesign notes;
* Complete remaining SETTINGS screen redesign notes;
* Complete NOTE section when more manual testing feedback is available.

## Demo Plan

The following fake weekly/monthly plan is used to test routine scheduling, dashboard visibility, history, occurrence generation, statistics, pause periods, and future custom recurrence behavior.

Recurrence types covered:

```md
1. daily;
2. weekly;
3. monthly;
4. custom weekly;
5. custom monthly.
```

Current app support:

```md
1. daily;
2. weekly;
3. monthly;
4. custom weekly;
5. custom monthly.
```

Target app support:

```md
1. daily;
2. weekly;
3. monthly;
4. custom weekly;
5. custom monthly.
```

### Fake Routine Definitions

| id    | name               | recurrence type | schedule                    | time  | purpose                                                                                                    |
| :---- | :----------------- | :-------------- | :-------------------------- | :---- | :--------------------------------------------------------------------------------------------------------- |
| R-001 | Morning reset      | daily           | every day                   | 07:00 | Validate daily routine generation and dashboard today view.                                                |
| R-002 | Evening journal    | daily           | every day                   | 22:00 | Validate daily completion, late completion, and statistics streaks.                                        |
| R-003 | Gym training       | custom weekly   | Monday, Wednesday, Friday   | 18:30 | Validate custom weekday selection. Currently approximated by weekly presets until custom support exists.   |
| R-004 | Language practice  | custom weekly   | Tuesday, Thursday, Saturday | 20:00 | Validate multiple selected weekdays and non-consecutive custom schedule.                                   |
| R-005 | Laundry cycle      | custom weekly   | Sunday                      | 11:00 | Validate single selected weekday as a custom weekly rule.                                                  |
| R-006 | Budget review      | monthly         | day 1 of each month         | 21:00 | Validate monthly recurrence and occurrence generation.                                                     |
| R-007 | Subscription audit | custom monthly  | day 15 of each month        | 19:30 | Validate custom monthly day selection. Currently equivalent to monthly day-of-month behavior if supported. |
| R-008 | Deep clean         | custom monthly  | day 28 of each month        | 10:00 | Validate short-month safety and monthly statistics.                                                        |

### Fake Weekly Schedule

| time  | monday                                     | tuesday                                                | wednesday                    | thursday                          | friday                       | saturday                          | sunday                                         |
| :---- | :----------------------------------------- | :----------------------------------------------------- | :--------------------------- | :-------------------------------- | :--------------------------- | :-------------------------------- | :--------------------------------------------- |
| 07:00 | Morning reset (daily)                      | Morning reset (daily)                                  | Morning reset (daily)        | Morning reset (daily)             | Morning reset (daily)        | Morning reset (daily)             | Morning reset (daily)                          |
| 10:00 |                                            |                                                        |                              |                                   |                              |                                   | Deep clean (custom monthly, when date matches) |
| 11:00 |                                            |                                                        |                              |                                   |                              |                                   | Laundry cycle (custom weekly)                  |
| 18:30 | Gym training (custom weekly)               |                                                        | Gym training (custom weekly) |                                   | Gym training (custom weekly) |                                   |                                                |
| 19:30 |                                            | Subscription audit (custom monthly, when date matches) |                              |                                   |                              |                                   |                                                |
| 20:00 |                                            | Language practice (custom weekly)                      |                              | Language practice (custom weekly) |                              | Language practice (custom weekly) |                                                |
| 21:00 | Budget review (monthly, when date matches) |                                                        |                              |                                   |                              |                                   |                                                |
| 22:00 | Evening journal (daily)                    | Evening journal (daily)                                | Evening journal (daily)      | Evening journal (daily)           | Evening journal (daily)      | Evening journal (daily)           | Evening journal (daily)                        |

### Demo Subtasks

#### Morning reset

```md
- drink water;
- check today dashboard;
- choose top priority;
- clear one missed item if any.
```

#### Evening journal

```md
- review completed items;
- write short note;
- mark blockers;
- plan tomorrow.
```

#### Gym training

```md
- warm up;
- main workout;
- cardio;
- stretch.
```

#### Language practice

```md
- vocabulary review;
- reading;
- speaking drill;
- mark progress.
```

#### Laundry cycle

```md
- load clothes;
- enable washing machine;
- hang clothes;
- fold clothes.
```

#### Budget review

```md
- check income;
- check expenses;
- update savings goal;
- export monthly note.
```

#### Subscription audit

```md
- check active subscriptions;
- cancel unused services;
- update payment notes.
```

#### Deep clean

```md
- clean desk;
- clean kitchen;
- clean bathroom;
- take trash out.
```

### Demo Validation Goals

Use this plan to validate:

* daily routines appear every day;
* custom weekly routines appear only on selected weekdays;
* monthly routines appear only on matching month days;
* custom monthly routines handle selected day-of-month behavior;
* dashboard defaults to today’s occurrences only;
* future occurrences remain accessible through specialized occurrence/upcoming menus;
* routine cards act on today’s occurrence without mutating the routine definition;
* statistics distinguish daily, custom weekly, and monthly completion patterns;
* paused days do not count as missed by default;
* backup/restore preserves recurrence type, occurrence references, and version history.

## Test Requirements

Generate and maintain tests from this specification.

### Unit Tests

Must cover:

* deadline status transitions;
* done-late behavior;
* recurrence generation;
* flexible weekly recurrence;
* flexible monthly recurrence;
* leap-day / short-month recurrence behavior;
* version creation;
* journal event creation;
* statistics calculation;
* pause period logic;
* Do Not Disturb logic;
* battery optimization state mapping;
* backup validation;
* subtask reset to pending;
* parent completion blocking while required subtasks are pending.

### Persistence Tests

Must cover:

* saving and loading Tasks;
* saving and loading Routines;
* saving nested subtasks;
* preserving version history;
* preserving journal records;
* occurrence records referencing correct versions;
* data integrity after edits;
* data integrity after restore;
* backup/restore version reference validation.

### Notification Tests

Must cover:

* scheduling notifications;
* preventing duplicate notifications;
* respecting Do Not Disturb;
* respecting paused routines;
* rescheduling after restart where supported;
* notification journal events;
* notification permission / unavailable-feature fallback behavior where practical.

### Regression Tests

Must cover:

* editing completed Routine does not mutate old records;
* editing completed Task does not mutate old records;
* late completion remains recorded as done late;
* paused days are not counted as missed;
* deleted or edited definitions do not break old statistics;
* status correction creates a journal entry;
* parent item cannot be completed while required subtasks are pending;
* routine-card direct occurrence interaction does not mutate the routine definition;
* routine history sort and today-anchor behavior;
* custom recurrence does not generate duplicates;
* backup restore does not corrupt existing data.

### UI or Integration Tests

Must cover where applicable:

* first launch onboarding;
* create Task;
* create Routine;
* complete Task;
* complete Routine occurrence;
* mark subtask done/skipped/missed/dismissed;
* reset subtask state back to pending;
* edit Routine and verify historical records remain correct;
* routine-card direct occurrence interaction;
* routine history sort and today-anchor behavior;
* view statistics;
* backup app data;
* restore app data;
* battery optimization dialog accept/decline flow;
* DND settings redirect fallback behavior where practical.

### Test Rules

* Use deterministic time handling;
* Do not depend directly on the real system clock;
* Use fake clocks for deadlines, recurrence, and statistics;
* Use fake repositories where appropriate;
* Test historical data integrity after every major state change;
* Keep tests sandboxed;
* Prefer domain and repository tests for core logic;
* Use Compose semantics for UI tests rather than fragile layout implementation details;
* Add or update tests for every behavioral change.

## Documentation Requirements

Keep the following files aligned:

```md
1. AGENTS.md;
2. README.md;
3. SPECS.md;
4. any architecture or implementation notes introduced later.
```

Rules:

* If route structure changes, update documentation;
* If core concepts change, update documentation;
* If tests or build commands change, update documentation;
* If new configuration flags are introduced, document them;
* If a TODO is resolved, remove or update it.

## Open TODO Index

* TODO: finalize Tasks screen redesign;
* TODO: finalize Routines screen redesign;
* TODO: finalize Statistics screen redesign;
* TODO: finalize Settings screen redesign;
* TODO: finalize Dashboard card customization UX;
* TODO: decide whether `Library` is still needed later; dismissed as mandatory for now;
* TODO: refine item-specific History / Occurrences / Properties filtering and larger-screen presentation;
* TODO: finalize Dashboard customization card list and default visibility;
* TODO: finalize flexible recurrence UI;
* TODO: finalize leap-day and short-month recurrence UX copy;
* TODO: finalize backup restore mode: merge, replace, or both;
* TODO: finalize DND permission/access policy;
* TODO: finalize quiet-hours behavior;
* TODO: finalize required first-release statistics visuals;
* TODO: audit and add missing Compose previews;
* TODO: define preview fixture conventions;
* TODO: decide whether screenshot tests are needed.
