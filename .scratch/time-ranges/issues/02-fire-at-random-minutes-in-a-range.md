# 02: Fire a chosen number of times at random minutes in a range

> **Coding gate:** do not start coding without the user's explicit go-ahead. The status means the ticket is complete, not that permission was given.

**What to build:** The user enters a start time, an end time and a count in each row of a Repeating Timer. On each selected day the Timer Fires that many times, at different random minutes in the range. For example, 18:31–18:40 with a count of 3 Fires three times.

Covers user stories 1–8, 10–12, 14, 18–21, 24 and 25.

**Blocked by:** 01

**Status:** ready-for-agent

- [ ] Each of the six rows has a checkbox, start button, end button and count box
- [ ] A new row has both times set to the current time and a blank count
- [ ] The count box is greyed out when the start and end are the same
- [ ] A Timer saved before its range starts Fires exactly its count that day, each at a different whole minute
- [ ] Both the start and end minutes can be picked, and neighbouring minutes are allowed
- [ ] New minutes are picked for each selected day
- [ ] A range with the same start and end Fires once at that time, whatever the count
- [ ] A blank count Fires once at a random minute in the range
- [ ] Each of these is refused with its own message: an end earlier than the start, a count of 0, a count above the number of minutes (the message gives the maximum), and two rows sharing a minute
- [ ] The Timers list shows `18:31–18:40 ×3`, or just the time for a one-minute range, and the exact next Fire
- [ ] "Vibrate and sound" applies to every Fire
- [ ] The conflict warning still works for fixed times
- [ ] Every row keeps its own values when the phone rotates
- [ ] Engine tests use a seeded source of randomness and check the rules over many days
- [ ] The README checklist covers setting a range, the refused inputs and rotation

**Note:** The rows are built from one layout, so their fields share view IDs. Android's automatic state restore would then copy the last row's values into every row on rotation. Turn off automatic saving for those fields and restore them by hand.
