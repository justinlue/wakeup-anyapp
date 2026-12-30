# 02: Fire a chosen number of times at random minutes in a range

> **Coding gate:** do not start coding without the user's explicit go-ahead. The status means the ticket is complete, not that permission was given.

**What to build:** The user enters a start time, an end time and a count in each row of a Repeating Timer. On each selected day the Timer Fires that many times, at different random minutes in the range. For example, 18:31–18:40 with a count of 3 Fires three times.

Covers user stories 1–8, 10–12, 14, 18–21, 24 and 25.

**Blocked by:** 01

**Status:** resolved

- [x] Each of the six rows has a checkbox, start button, end button and count box
- [x] A new row has both times set to the current time and a blank count
- [x] The count box is greyed out when the start and end are the same
- [x] A Timer saved before its range starts Fires exactly its count that day, each at a different whole minute
- [x] Both the start and end minutes can be picked, and neighbouring minutes are allowed
- [x] New minutes are picked for each selected day
- [x] A range with the same start and end Fires once at that time, whatever the count
- [x] A blank count Fires once at a random minute in the range
- [x] Each of these is refused with its own message: an end earlier than the start, a count of 0, a count above the number of minutes (the message gives the maximum), and two rows sharing a minute
- [x] The Timers list shows `18:31–18:40 ×3`, or just the time for a one-minute range, and the exact next Fire
- [x] "Vibrate and sound" applies to every Fire
- [x] The conflict warning still works for fixed times
- [x] Every row keeps its own values when the phone rotates
- [x] Engine tests use a seeded source of randomness and check the rules over many days
- [x] The README checklist covers setting a range, the refused inputs and rotation

**Note:** The rows are built from one layout, so their fields share view IDs. Android's automatic state restore would then copy the last row's values into every row on rotation. Turn off automatic saving for those fields and restore them by hand.

## Comments

Implementation complete. Added the six-row editor, count validation and persistent daily picks in `1742a81`. Grouped the state of each row for rotation in `1e55a07`.

The checks above record implementation only. The app is unbuilt and the engine tests have not run. Ticket 06 covers the work computer build, engine tests and vivo phone checks.
