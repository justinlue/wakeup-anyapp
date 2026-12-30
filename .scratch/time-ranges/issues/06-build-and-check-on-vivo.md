# 06: Build and check on a vivo phone

**What to build:** The user builds the feature on their work computer and confirms that it works on a vivo phone. The code can't be compiled or tested on the computer where it is written, so it is unbuilt until this ticket.

**Blocked by:** 03, 04 and 05. An extra build after 02 is recommended, to catch compile errors early.

**Status:** ready-for-human

- [ ] The vivo branch builds on the work computer
- [ ] All engine tests pass there
- [ ] Before updating, the installed version has at least one Repeating Timer with several times. After updating in place, each time appears unchanged and Fires
- [ ] 18:31–18:40 with a count of 3 Wakes the Target App three times at three different minutes, and the Event Log shows three Fires
- [ ] The next day's minutes are picked anew
- [ ] A blank count, and a range with the same start and end, each Fire once
- [ ] Rotating the edit screen keeps each row's own values
- [ ] The edit row fits the screen with the phone's normal font size and 12/24-hour setting
- [ ] A range works with the screen off and the phone locked
- [ ] The rest of the README checklist for Time Ranges passes

**Note:** If the Target App is still in front from the previous minute, the next Fire has no visible effect. On a locked phone, two close Fires can share one unlock. Use the Event Log to count Fires.
