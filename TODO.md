# PROMPT

keep working on the project. be sure to remember `AGENTS.md`, `README.md` and `SPECS.md` rules... update the project markdown documents if it is needed.

## TASK

continue to finish the remaining TODOs, which are...

1. Deferred the broader item-level Properties, filtered item-specific History, and version-history dialogs for tasks and routines;
2. Deferred the battery-optimization dialog redesign, larger Tasks/Routines/Statistics layout changes, and screenshot-test work.

## NOTES

below are the things that human reviewer noted after conducting a eye test...

1. update the "No tasks/routines yet" placeholders to display a centered icon and a text instead. refer to the button as not "+", but as miniature version of that button's icon;
2. when I hold various buttons like "+" or navbar buttons, I don't see captions being shown, consider adding them to improve accessibility;
3. in new task/routine dialogs, consider using carousel type of scrolling for chips so they won't get wrapped around taking up vertical space, add subtle fading effect to the edges;
4. consider adding manual time enter ability by tapping of the desired variable (hour,minute) in the time picker dialogs;
5. make the text inside the "scheduled date and time" not selectable or clickable, make it static;
6. in new task/routine dialogs, when displaying subtask chips/pills, display a order number at the head of the chip;
7. in new/task/routine dialogs, ensure "add subtask" button is below the subtasks carousel element, like this...

```md
<subtask><subtask><subtask><etc>
<add_subtask>

```

8. in new task/routine dialogs, change "no deadline" string to "none";
9. in new task/routinie dialogs, change "pick date/time" to "set date/time";
10. in task/routine card, change "pending/done/(etc)" to their icon counterparts, and show label on tap & hold gesture;
11. in task/routine card, change "reopen/edit/archive/occurrences/pause" label with their icon counterparts;
12. mark the task/routine automatically as done/late when all of subtasks are marked other than "pending";
13. add new states to the task and routine called "done partially", which will be used if one of the subtasks are skipped or dismissed;
14. ensure the auto task/routine mark as done on subtask completion feature works properly and gives proper statuses based on the subtasks statuses;
15. if user wants to set task/routine status manually when there are incomplete subtasks, display a confirmation dialog. do not ask for confirmation if there are no subtasks;
16. in the task/routines screen, display only active and today's or future tasks, when task is mark as done or dismissed (i.e., no longer pending) - move it to their designated category below. for example, currently tasks screen have "today's tasks", add a new one "completed", "dismissed", "archived";
17. ensure the tasks and routines can be dismissed (for one occurrence if it is a routine) - all controls are for one occurrence only;
18. in the tasks/routines card entry, also use the horizontal carousel view for the chips with fade;
19. make buttons align right, not left (globally);
20. in the routine card entry, replace "pause 7d" with "freeze" which will ask the user for how much long time they want to freeze the selected routine, also provide manual entry support for range, or provide date picker with A-B selection logic with visualization;
21. make overall (global) interface more compact, the elements like buttons or the navbar is too big - consider adding a scale option in the settings - default is 100% - but also make buttons overall globally smaller and less bloated;
22. in the statistics screen, at the top, the "completed/missed/success/streak" cards which are uncolored - remove them, because they are already present in the dashboard;
23. regarding routine's logic, replace the weird "generate" logic with auto-incrementing logic so the user won't have to manually get new occurrences of routines, in other words, completely remove or hide this logic from the user and from the statistics, make it seem routines appear automatically and smoothly;
24. in the statistics view, in the "detailed statistics" section, consider reworking this element to be like this...

```md
<card>
    <icon><progressbar><value>
    <done_on_time>
</<card>>
<etc>

```

25. make all elements in the statistics be placed in cards with arrows at the right side, that act as an accordion which can hide and show content, make accordions remember their last state;
26. make "journal audit log" card be collapsed by default, and add useful filters and control to its view, add search bar inside of it and rework it to be "its own separate little world" - I mean it by function wise. alsoapply this request to "recent task versions" and "recent routine version" as well;
27. in the statistics screen, also put the "journal audit log" at the end of the elements;
28. in settings page, replace "material you dynamic color" with icon representing color palette with magic; (pick the closest one by description)
29. remove the "save internal backup" option from the settings screen, if this feature is used in tests, leave it only for tests;
30. in the settings screen, remove the "enable quiet hours" feature, since DND is managed by the android system, no need to reinvent the wheel;
31. add icons to the "storage" section in the settings screen, as overview of the app state;
32. in the UI elements, ensure all icons have a text label that will be shown on long tap;
33. add task/routine delete feature which will erase the target task/routine from the history and journal, add confirmation as well;
34. ensure the project uses shared libs to provide convenient way to reuse repetitive logic, for example confirmation logic, date picker logic, time picker logic, etc - analyze the code base and merge similar or equal functions or components into one;
35. in task/routine create dialog, consider changing "deadline after schedule" text input field to dynamic scrolling number picker (like on an iphone);
36. the coloring/theming of the application is a little bit broken, like icons and elements colors do not match in certain cases, figure and fix;
37. in settings screen, the battery optimization card's color stays the same, implement this logic - if battery optimization is disabled - green "all ok" battery card, if optimization is set to "optimizaed" - show yellow warning, if optimization is set to "restricted" - then show red error notice card color. change the battery card text based on the current state;
38. note on the cards design and behavior, make all cards expand to the edges of parent elements, in other words, make cards take up all horizontal space, so they will look normalized, ensure they won't overflow;
39. ensure overall app logic is robust and the performance is good;
40. add markdown support in the global application text display if possible. after adding markdown support, show journal hashes, task names and other variable named in inline code blocks (backticks).
