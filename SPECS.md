# PROMPT

Complete the task while following the project guidelines, existing architecture, and provided template.

## TASK

Implement a lightweight Android app for task planning, routine tracking, notifications, journaling, and habit statistics.

The app must be...

- lightweight: low battery usage, efficient storage, minimal background work;
- easy to use: simple flows for creating, editing, completing, and reviewing items;
- intuitive: clear navigation, readable states, helpful empty screens, and foolproof user interactions.

The app must support...

1. one-time tasks;
2. recurring routines;
3. nested subtasks;
4. local notifications;
5. deadlines and late completion tracking;
6. integrated documentation and help pages;
7. first-launch onboarding;
8. dashboard summaries;
9. detailed statistics and insights;
10. full historical journal/audit log;
11. task/routine versioning;
12. backup and restore of app data.

## CORE CONCEPTS

### Task

A Task is a standalone one-time item scheduled by the user.

Example...

```md
name: meetup with friend
desc: go to play in computer cafe and more
date: 2026-04-03
time: 19:00
subtasks...
    - computer cafe
    - KFC
    - bowling
````

Required fields...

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

Rules...

- A Task is not recurring.
- A Task may contain nested subtasks.
- Subtasks may contain...
  + name; (!)
  + description;
  + child subtasks;
  + status.
- Subtasks must not have their own recurrence.
- A Task cannot be marked as completed while any required subtask is unmarked.
- Subtasks may be marked as...
  + pending;
  + done;
  + skipped;
  + missed;
  + dismissed.
- All subtask status changes must be recorded in the journal.

### Routine

A Routine is a recurring item made of one or more tasks/subtasks.

Example...

```md
name: do laundry
desc: wash up my clothes
startDate: 2026-04-02
time: 21:30
subtasks...
- load clothes
- enable washing machine
- hang clothes
- iron clothes
- sort clothes

```

Required fields...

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

Rules...

- A Routine must contain at least one task or subtask.
- Every scheduled Routine occurrence must be stored separately.
- Completing or missing a Routine occurrence must not modify the Routine definition.
- Editing a Routine must create a new version.
- Past occurrences must keep references to the exact Routine version used at that time.
- Routine occurrences cannot be completed while required subtasks are still unmarked.

## DEADLINES

Tasks and Routine occurrences must support customizable deadline behavior.

Supported deadline modes...

```md
1. disabled;
2. exact date/time;
3. relative duration after scheduled time;
4. manually extended by user.

```

Rules...

- If the deadline passes, the item becomes missed.
- The user must still be able to complete a missed item later.
- Late completion must be recorded as `done late`.
- Store scheduled time, deadline time, missed time, and actual completion time.
- If required subtasks are still pending, the parent item must not be marked completed.
- Users may extend the deadline when a real-life step takes longer, such as waiting for clothes to dry.
- Deadline extension must be recorded in the journal.
- Apply a reasonable maximum deadline limit, for example days or months, not years.
- Prevent invalid values such as negative durations, impossible dates, or unrealistic long deadlines.

## VERSIONING

Tasks and Routines must use immutable versioning similar to Git-style history.

Requirements...

- Every meaningful edit creates a new version.
- Historical records must reference the exact version active at the time.
- Editing a Task or Routine must not rewrite old records.
- Statistics must remain correct after edits.
- Each version must store...
  + version id;
  + parent version id;
  + entity id;
  + version number;
  + snapshot data;
  + createdAt;
  + change reason if available.

Example...

- User completes Routine version 1 on `2026-04-02`.
- User edits the Routine on `2026-04-03`.
- Future occurrences reference version 2.
- The `2026-04-02` record still references version 1.
- Statistics include both versions without corrupting history.

## JOURNAL AND AUDIT HISTORY

The app must maintain a linear journal of all important user and system actions.

Record events such as...

```md
1. task created;
2. task edited;
3. task deleted;
4. routine created;
5. routine edited;
6. routine deleted;
7. occurrence generated;
8. status changed;
9. subtask marked done;
10. subtask skipped;
11. subtask missed;
12. subtask dismissed;
13. deadline passed;
14. deadline extended;
15. item marked missed;
16. item marked done late;
17. item reopened;
18. item marked undone;
19. item marked done again;
20. notification scheduled;
21. notification dismissed;
22. backup created;
23. restore completed.

```

Rules...

- Journal records must be append-only where possible.
- Do not silently overwrite historical state.
- The user must be able to inspect historical actions from statistics/history screens.
- Cross-reference journal entries with tasks, routines, versions, occurrences, and completion records.

## APP STRUCTURE

Implement the following main sections.

### Dashboard

The Dashboard must show...

- today’s Tasks;
- today’s Routine occurrences;
- upcoming items;
- overdue/missed items;
- short statistics summary;
- current streaks;
- quick actions for creating Tasks and Routines.

### Routines

The Routines section must allow users to...

- view routines;
- create routines;
- edit routines;
- pause routines;
- act on the current occurrence directly from the routine card without mutating the routine definition itself;
- inspect routine history;
- view generated occurrences;
- view version history where appropriate.

Interaction requirements...

- Routine cards should surface the current actionable occurrence using this priority:
  + today’s pending or missed occurrence;
  + otherwise the nearest upcoming pending occurrence;
  + otherwise none.
- Routine definition subtasks are templates and must not be directly toggled from the routine card.
- Routine history should default to chronological ascending order, allow reversing the order in-place, and jump to today when the dialog opens when such an occurrence exists.

### Tasks

The Tasks section must allow users to...

- view tasks;
- create tasks;
- edit tasks;
- delete tasks;
- complete tasks;
- reopen tasks;
- manage subtasks.

Subtask interaction requirements...

- Subtask controls should be compact and chip-based.
- Tapping a subtask chip should open an action menu.
- Pending subtasks should expose `done`, `skip`, and `dismiss`.
- Non-pending subtasks should expose `mark pending`.
- Long-pressing a non-pending subtask chip should reset it back to pending.
- The same chip interaction model should be used consistently for tasks, routine current occurrences, and routine history occurrences.

### Statistics

The Statistics section must show historical Tasks and Routine occurrences with their statuses.

Users must be able to...

- view past completions;
- view missed items;
- view done-late items;
- inspect when an item was completed;
- inspect when it was missed;
- inspect when it was marked undone;
- inspect when it was marked done again;
- edit status when correction is needed;
- view journal history for any record.

Status correction must create a new journal entry instead of silently replacing history.

Presentation requirements...

- The statistics screen should not be text-only.
- Include lightweight visual summaries such as charts, bars, heatmaps, or similar infographics derived from existing historical source data.
- Keep the journal and version-history sections below the visual summary so the screen remains auditable.

## STATISTICS AND INSIGHTS

Implement useful and engaging statistics.

Include...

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

Visuals should include, where practical...

- daily heat maps;
- monthly calendar view;
- yearly contribution-style grid;
- success-rate charts;
- streak cards;
- timeline view;
- status distribution chart;
- routine/task comparison cards;
- interactive filters by date, status, task, routine, and version.

Rules...

- Statistics must be computed from historical records and journal data.
- Do not use derived statistics as the only source of truth.
- Editing a Routine must not rewrite previous statistics.
- Paused days should not count as missed unless explicitly marked missed.
- Status corrections must be reflected through journal-based recalculation.

## ONBOARDING AND HELP

The app must include integrated documentation and help pages.

First launch flow...

- introduce the app purpose;
- explain Tasks;
- explain Routines;
- explain subtasks;
- explain deadlines;
- explain statistics;
- explain notifications;
- explain battery optimization;
- guide the user through the main UI.

Rules...

- Onboarding must be skippable.
- Onboarding must support swipe navigation together with explicit back/next actions.
- Onboarding layout must respect status bar and bottom navigation / gesture insets.
- Help pages must remain accessible later from settings or another suitable location.
- Use short practical explanations, not long documentation walls.

## BATTERY OPTIMIZATION

During launch, the app must ask the user to disable battery optimization for reliable notifications.

Dialog options...

```md
1. Accept;
2. Decline;
3. Do not show again.

```

Behavior...

- `Accept` opens the system battery optimization exemption dialog directly for the current app where supported.
- `Decline` closes the dialog without disabling future reminders.
- `Do not show again` suppresses this prompt.
- The user must still be able to manage this later from Settings.

Settings screen must show battery optimization status...

```md
1. red card...
   - optimization is enabled and may block notifications;

2. yellow card...
   - optimization is balanced, optimized, restricted, or uncertain;

3. green card...
   - optimization is disabled or unrestricted for this app.

```

Rules...

- Do not mislead the user if exact status cannot be detected on a device.
- Use safe fallbacks for different Android versions and OEM behavior.
- Avoid excessive background work regardless of optimization state.

## DO NOT DISTURB

The app must support Do Not Disturb awareness.

Requirements...

- Redirect the user to system Do Not Disturb settings when configuration is needed.
- Prefer the regular user-facing DND configuration screen over the app-access management screen.
- If the preferred DND settings screen is unavailable on a device, fall back safely without sending the user to the wrong settings page.
- Respect the app’s own quiet hours if implemented.
- Suppress non-critical notifications during configured quiet periods.
- Do not request unnecessary permissions.

## PAUSE PERIOD

The user must be able to pause routines during vacations, trips, or other breaks.

Pause fields...

```md
1. start date; (!)
2. end date; (!)
3. affected routines; (!)
4. reason.

```

Rules...

- Paused routines must not generate missed records by default.
- Paused days must be visible in statistics.
- Pause and resume events must be recorded in the journal.

## BACKUP AND RESTORE

The user must be able to backup and restore all app data except cache.

Backup must include...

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

Rules...

- Exclude cache and temporary files.
- Validate backup structure before restore.
- Prevent restore from corrupting existing data.
- Prefer safe import/merge or explicit replace behavior, depending on project conventions.
- Record backup and restore actions in the journal.

## FOOLPROOFING REQUIREMENTS

The app must protect users from common mistakes.

Include safeguards for...

- empty required fields;
- invalid dates;
- invalid time values;
- impossible recurrence rules;
- duplicate notification scheduling;
- unrealistic deadlines;
- deleting items with history;
- editing completed historical records;
- restoring invalid backup files;
- completing parent items while subtasks are still pending;
- accidentally losing data.

Use confirmations for destructive actions.

Prefer soft delete or archived state when historical data exists.

Show clear messages explaining what happened and how the user can fix it.

## DATA REQUIREMENTS

Use persistent local storage for all core data.

Store at minimum...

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

Rules...

- Preserve data integrity across edits, deletes, version changes, backup, restore, and app restarts.
- Historical records must remain readable even if the original Task or Routine is edited or deleted.
- Use stable identifiers for cross-referencing.

## NOTIFICATIONS

Implement local notification support.

Requirements...

- Notify users about upcoming Tasks and Routine occurrences.
- Respect Do Not Disturb behavior.
- Respect Pause Periods.
- Avoid duplicate notifications.
- Reschedule notifications after device restart where supported.
- Keep scheduling efficient and battery-conscious.
- Record notification scheduling and important notification actions in the journal.

## IMPLEMENTATION GUIDE

Follow the existing project structure from the provided context.

Requirements...

- keep implementation simple and maintainable;
- avoid unnecessary abstractions;
- use clear domain naming;
- separate UI, domain, persistence, scheduling, and statistics logic where the architecture allows it;
- write self-explanatory code;
- validate user input;
- handle empty states, loading states, and error states;
- avoid crashes on invalid or incomplete data;
- preserve backward compatibility where possible;
- prefer deterministic logic for dates, deadlines, recurrence, and statistics.

## TEST REQUIREMENTS

Generate tests from the specification.

Include...

```md
1. unit tests...
   - deadline status transitions;
   - done-late behavior;
   - recurrence generation;
   - version creation;
   - journal event creation;
   - statistics calculation;
   - pause period logic;
   - Do Not Disturb logic;
   - battery optimization state mapping;
   - backup validation.

2. persistence tests...
   - saving and loading Tasks;
   - saving and loading Routines;
   - saving nested subtasks;
   - preserving version history;
   - preserving journal records;
   - occurrence records referencing correct versions;
   - data integrity after edits;
   - data integrity after restore.

3. notification tests...
   - scheduling notifications;
   - preventing duplicate notifications;
   - respecting Do Not Disturb;
   - respecting paused routines;
   - rescheduling after restart where supported.

4. regression tests...
   - editing completed Routine does not mutate old records;
   - editing completed Task does not mutate old records;
   - late completion remains recorded as done late;
   - paused days are not counted as missed;
   - deleted or edited definitions do not break old statistics;
   - status correction creates a journal entry;
   - parent item cannot be completed while required subtasks are pending.

5. UI or integration tests where applicable...
   - first launch onboarding;
   - create Task;
   - create Routine;
   - complete Task;
   - complete Routine occurrence;
   - mark subtask done/skipped/missed/dismissed;
   - reset subtask state back to pending;
   - edit Routine and verify historical records remain correct;
   - routine-card direct occurrence interaction;
   - routine history sort and today-anchor behavior;
   - view statistics;
   - backup app data;
   - restore app data.

```

Testing rules...

- Use deterministic time handling.
- Do not depend directly on the real system clock.
- Use fake clocks for deadlines, recurrence, and statistics.
- Use fake repositories where appropriate.
- Test historical data integrity after every major state change.

## TREE

Below is the project structure...

[@project]

## CONTEXT

Below are the project files...

<@dir:/>
