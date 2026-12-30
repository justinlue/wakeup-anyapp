# Time Ranges: random Fires within a start and end time

Status: ready-for-agent

> **Coding gate:** the user approved this design on 2026-12-30, but do not start coding without their explicit go-ahead. The label means the spec is complete, not that permission was given.

Terms in capitals (Timer, Time Range, Fire, Wake and so on) are defined in the project glossary. This spec replaces the fixed clock times of a Repeating Timer. Everything else in the Wake Timers spec still applies.

## Problem Statement

A Repeating Timer can Fire at up to six fixed clock times. The user wants the Target App Woken several times within a period, at times that aren't fixed in advance. Today they would have to choose every time by hand, and the times would be the same on every selected day.

## Solution

Each of the six rows of a Repeating Timer becomes a Time Range: a start time, an end time and a count. On each selected day, the app picks that many different minutes at random within the range and Fires at each one. For example, 18:31–18:40 with a count of 3 Fires three times, at three different minutes from 18:31 to 18:40.

When the start and end are the same, the Timer Fires once at that time, whatever the count. When the count is blank, it Fires once at a random minute in the range.

## User Stories

### Setting Time Ranges

1. As a phone user, I want to enter a start time, an end time and a count, so that a Repeating Timer Fires that many times between them.
2. As a phone user, I want up to six Time Ranges in one Repeating Timer, so that I can cover several parts of the day.
3. As a phone user, I want to switch each row on or off while editing, so that I only use the ranges I need.
4. As a phone user, I want a blank count to mean one Fire at a random minute in the range, so that I can leave it out in the simple case.
5. As a phone user, I want a range with the same start and end to Fire once at that time and ignore the count, so that I can still use a fixed time.
6. As a phone user, I want the count box greyed out when the start and end are the same, so that I can see it has no effect.
7. As a phone user, I want a new row to start at the current time with a blank count, so that it behaves like a single time until I widen it.
8. As a phone user, I want my entries kept when the phone rotates, so that I don't have to enter them again.
9. As a phone user, I want One-time Timers and Countdowns to stay as they are, so that nothing else I use changes.

### Random Fires

10. As a phone user, I want every Fire in a range to be at a different minute, so that the count is the number of separate Fires.
11. As a phone user, I want both the start and end minutes to be possible, so that the range means what it says.
12. As a phone user, I want new minutes picked for each selected day, so that the times aren't the same every day.
13. As a phone user, I want a day's minutes to stay fixed once picked, so that reopening the app or restarting the phone doesn't change them.
14. As a phone user, I want "Vibrate and sound" to apply to every Fire, so that each one is noticeable.

### Starting partway through a range

15. As a phone user, I want a Timer saved partway through its range to fit the whole count into the minutes left today, so that it starts straight away.
16. As a phone user, I want the range to start on the next selected day if the count no longer fits, so that a day never has only part of the count because of when I saved.
17. As a phone user, I want switching a Timer on to work the same way as saving it, so that the result is predictable.

### Refused input and warnings

18. As a phone user, I want an end earlier than the start refused with a clear message, so that I know ranges can't cross midnight.
19. As a phone user, I want a count of 0 refused with a clear message, so that I can't save a range that never Fires.
20. As a phone user, I want a count higher than the number of minutes refused with a message giving the maximum, so that I know what to enter.
21. As a phone user, I want two ranges in one Timer that share a minute refused, so that I always get the number of Fires I asked for.
22. As a phone user, I want a warning when two Timers may Fire at the same minute on the same day, so that I can avoid one app covering another.
23. As a phone user, I want to save despite that warning, so that I stay in control.

### Seeing what will happen

24. As a phone user, I want each range and its count in the Timers list, so that I can check my settings.
25. As a phone user, I want the exact next Fire in the Timers list, so that I know when to expect it.

### Missed Fires, restarts and clock changes

26. As a phone user, I want a Fire more than 60 seconds late reported as a Missed Timer and never made up, so that an app doesn't open at an unexpected time.
27. As a phone user, I want several missed Fires of one Timer to produce one notification, so that I'm not flooded after switching the phone on.
28. As a phone user, I want the remaining Fires of a day to continue after a missed one, so that one failure doesn't stop the rest.
29. As a traveller, I want picked minutes to follow the phone's local time, so that 18:31–18:40 always means local time.
30. As a phone user, I want turning the clock back not to repeat a day that has already Fired, so that I don't get extra Fires.

### Updating

31. As an existing user, I want each saved clock time to become a range with the same start and end, so that my Timers Fire as before without being set again.
32. As a vivo, Xiaomi or OPPO user, I want the same behaviour on every phone, so that the setup steps are the only difference.

## Implementation Decisions

### Rules

- A Time Range is a start and end minute of the day plus a count. Both ends are included, so the maximum count is the end minus the start, plus one. A range with the same start and end always has a count of 1. The end can't be earlier than the start.
- A Repeating Timer has one to six Time Ranges, kept in start order, with no minute shared between them.
- A One-time Timer is treated internally as a single one-minute range, so all clock Timers share one scheduling path. Its behaviour doesn't change.
- Minutes are picked uniformly at random, with no minimum gap. Neighbouring minutes are allowed.
- A Timer stores the picked day, that day's minutes and which one is next. Only the next Fire has an alarm, as before.
- When a day's minutes are used up, the next selected day's minutes are picked at once, so that the next Fire can be shown.
- Saving or switching on picks from the minutes still ahead today, separately for each range. A range whose count doesn't fit is left out for today. Any saved edit counts as saving, even a change of label.
- If the phone was off since before a day's minutes were picked, they are picked across the whole range when the app next runs. Those already past are skipped.
- A day's picks don't change once made. If the clock or time zone moves back to an earlier day, or to before the time of saving, a day on which nothing has been handled becomes available again.
- The conflict warning compares the minutes at which each Timer could Fire over the next seven days, not the minutes already picked, and says "may". A Countdown or One-time Timer has only its one Fire time.

### Modules

- **Timer engine**: takes a source of randomness, supplied by default, picks and advances each day's minutes, and checks for conflicts.
- **Timer storage**: saves ranges and picks. Timers in the old format are converted when loaded: each fixed time becomes a one-minute range, duplicates are merged and the pending Fire is kept.
- **Edit Timer screen**: each row has a checkbox, start button, end button and count box. Each refusal has its own message.
- **Timers screen**: shows each range as start–end ×count, or just the time for a one-minute range.
- Alarms, the Wake flow, Keep Alive and the phone-specific setup steps don't change.

### Rollout

- Build on the vivo branch first. After the user has checked it on a vivo phone, copy the same commit to the Xiaomi and OPPO branches. The main branch is left alone.

## Testing Decisions

- **What makes a good test:** it describes something that happens to the app and checks the visible result: which alarm is scheduled, which app is Woken, which notification is shown and what is refused. It doesn't check how minutes are picked internally.
- **One seam:** all automated tests use the Timer engine's public interface with the existing in-memory stand-ins, plus a seeded source of randomness. No new seam is needed.
- **Random behaviour** is tested by its rules over many days (count, different minutes, within the range, both ends reachable). When the count fills the range, exact times are checked.
- **What the engine tests cover:** counts and limits, one-minute ranges, new picks each day, picks surviving a restart, starting partway through a range, reopening without extra Fires, missed Fires, phone off overnight, clock and time zone changes, refused input and the conflict warning.
- **Prior art:** the existing Timer engine tests. Tests for fixed times are kept, using one-minute ranges.
- **What needs the real phone:** the edit screen, rotation, the list and conversion of saved Timers are covered by the README checklist.
- The code can't be compiled or tested on the computer where it is written. It must be described as unbuilt until the user has built it on their work computer.

## Out of Scope

- Time Ranges for One-time Timers and Countdowns.
- Ranges that cross midnight. Two rows can be used instead.
- A minimum gap or even spacing between Fires.
- Times picked to the second.
- Making up missed Fires.
- Avoiding clashes with other Timers when picking minutes.
- Opening Timers saved by this version in an older version of the app.

## Further Notes

- A Wake only brings the Target App to the front. If it is still in front from the previous minute, the next Fire has no visible effect, although the Event Log records it. On a locked phone, two close Fires can share one unlock.
- Switching a Timer off and on, or editing it, partway through a range starts that day's count again. The day can then have more Fires than the count.
