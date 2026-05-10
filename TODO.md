# PROMPT

keep working on the project. be sure to remember `AGENTS.md`, `README.md` and `SPECS.md` rules... update the project markdown documents if it is needed.

## TASK

continue to finish the remaining TODOs, which are...

1. Continue the larger Tasks/Routines/Statistics layout changes that were intentionally deferred;
2. Decide on screenshot-test coverage after the remaining UI redesign stabilizes.

## NOTES

below are the things that human reviewer noted after conducting a eye test...

1. when I hold various buttons like "+" or navbar buttons, I don't see captions being shown, consider adding them to improve accessibility;
2. in new task/routine dialogs, consider using carousel type of scrolling for chips so they won't get wrapped around taking up vertical space, add subtle fading effect to the edges;
3. consider adding manual time enter ability by tapping of the desired variable (hour,minute) in the time picker dialogs;
4. make the text inside the "scheduled date and time" not selectable or clickable, make it static;
5. in new task/routine dialogs, when displaying subtask chips/pills, display a order number at the head of the chip;
6. in new/task/routine dialogs, ensure "add subtask" button is below the subtasks carousel element, like this...

```md
<subtask><subtask><subtask><etc>
<add_subtask>

```

7. in new task/routinie dialogs, change "pick date/time" to "set date/time";
8. in the tasks/routines card entry, also use the horizontal carousel view for the chips with fade;
9. make buttons align right, not left (globally);
10. make overall (global) interface more compact, the elements like buttons or the navbar is too big - consider adding a scale option in the settings - default is 100% - but also make buttons overall globally smaller and less bloated;
11. in the statistics view, in the "detailed statistics" section, consider reworking this element to be like this...

```md
<card>
    <icon><progressbar><value>
    <done_on_time>
</<card>>
<etc>

```

12. make all elements in the statistics be placed in cards with arrows at the right side, that act as an accordion which can hide and show content, make accordions remember their last state;
13. make "journal audit log" card be collapsed by default, and add useful filters and control to its view, add search bar inside of it and rework it to be "its own separate little world" - I mean it by function wise. alsoapply this request to "recent task versions" and "recent routine version" as well;
14. in the UI elements, ensure all icons have a text label that will be shown on long tap;
15. add task/routine delete feature which will erase the target task/routine from the history and journal, add confirmation as well;
16. ensure the project uses shared libs to provide convenient way to reuse repetitive logic, for example confirmation logic, date picker logic, time picker logic, etc - analyze the code base and merge similar or equal functions or components into one;
17. in task/routine create dialog, consider changing "deadline after schedule" text input field to dynamic scrolling number picker (like on an iphone);
18. the coloring/theming of the application is a little bit broken, like icons and elements colors do not match in certain cases, figure and fix;
19. note on the cards design and behavior, make all cards expand to the edges of parent elements, in other words, make cards take up all horizontal space, so they will look normalized, ensure they won't overflow;
20. ensure overall app logic is robust and the performance is good;
21. add markdown support in the global application text display if possible. after adding markdown support, show journal hashes, task names and other variable named in inline code blocks (backticks).
