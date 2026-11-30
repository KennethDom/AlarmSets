# AlarmSets — Feature Concept (input for Goldfish brainstorm)

Platform: native Android app, Kotlin + Jetpack Compose + Material 3, minSdk 24, targetSdk 37. Project is an empty Android Studio template today. Will be published on Google Play. Fully offline: no accounts, no internet, no ads, no payments.

Target users: students, workers, people who oversleep.

Problem: stock alarm apps show every alarm in one flat list. People who set many alarms (6:00, 6:05, 6:10 ... 6:30) must scroll a long list to find and toggle e.g. a 17:00 alarm.

## Groups
- Alarms are organized in named groups (e.g. "Escuela", "Trabajo", "Fin de semana").
- Each group has a manual on/off switch (slider). Groups are NOT scheduled automatically by weekday; user toggles them by hand (author's explicit decision).
- Each alarm also has its own switch. An alarm rings only if its own switch is on AND (it has no group OR its group is on).
- An alarm belongs to exactly one group, or to no group (ungrouped alarms allowed).
- Conflict warning: when creating/editing an alarm at a time that equals an alarm that is enabled in another group that is also enabled, warn the user. If the other alarm or its group is off, no warning.

## Onboarding
- First launch asks what the user will use the app for (e.g. student, worker) and which visual design they want.
- The answer creates a default group (e.g. "Escuela" for student). Design can be changed later.

## Designs (themes)
- Several full visual designs: change colors, how alarm cards look, and layout/distribution.
- Each design is inspired by a phone-maker's clock style (Samsung-like, Motorola-like, Apple-like ...) but with own names and visible differences, not copies (trademark/trade dress risk on Google Play).
- Each design also has its own "default" dismiss gesture, inspired by that maker's style (e.g. slide a circle, tap a big button).

## Dismissing (mini-games)
Per alarm, user picks a dismiss method:
1. Math: add or subtract, at most two operands, never three.
2. Tic-tac-toe vs a weak AI so the player can win.
3. Press and hold.
4. Balloons appear; pop N of them.
5. Default: the active design's gesture.
Three difficulty levels chosen per alarm:
| Game | Easy | Normal | Hard |
| Math | 1 digit (7-1) | 2 digits (17+12) | 2 digits with carry, 3 problems in a row |
| Tic-tac-toe | AI random | AI sometimes blocks | AI usually blocks but beatable; draw = new game |
| Hold | 5 s | 10 s | 15 s |
| Balloons | 3 | 6 | 10, faster |

## Timeout and snooze
- The dismiss screen shows a 30-second countdown ring at the top with the number in the middle.
- If the game is not solved in 30 s, the alarm is SNOOZED (not dismissed); after the snooze limit is reached the alarm stops for good. This is the escape hatch for emergencies / broken games.
- Snooze is a separate button and does not require the game. Per alarm: interval (5/10/15/30 min) and count (3/5/unlimited), default 5 min x 3. Dismiss requires the game.

## Success criteria
- Alarms grouped clearly; intuitive; few buttons and screen changes.
- Create an alarm inside a group: max 3 taps. Toggle a group: 1 tap.
