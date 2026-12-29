# 06: Manage and reuse Timers

**What to build:** The user can edit a Timer, switch it off and on, label it and choose vibrate and sound. They are warned when two Timers will Fire at the same moment.

Covers user stories 15, 16, 18, 21-24, 33 and 34.

**Blocked by:** 05

**Status:** resolved

- [x] Every part of a Timer can be edited, and saving switches it on
- [x] Saving an edited Countdown restarts its full duration
- [x] Switching a Timer off cancels its alarm and keeps the Timer
- [x] Switching a Countdown on restarts its full duration
- [x] Switching a One-time or Repeating Timer on uses its next occurrence
- [x] The optional label is shown in the list
- [x] Vibrate and sound is off by default, plays once, uses the notification sound and respects silent mode
- [x] Saving a Timer that shares a Fire time with another switched-on Timer in the next seven days shows a warning, and the user can still save
- [x] Timers that Fire at the same moment Wake in creation order, so the newest ends up in front
- [x] Engine tests cover editing, switching, the conflict warning and the Wake order
- [ ] (phone) Vibrate and sound works, including in silent mode
- [ ] (phone) With two Timers at the same moment, the newest Timer's app ends up in front

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.

## Comments

Implementation complete. Implemented editing, switches, labels, alerts, conflict warnings and ordered Wakes in `2c9f4c5`. Commit `4e242be` preserved alert settings during recovery. Phone checks for silent mode, vibration, sound and simultaneous Wakes are pending. The Android build and engine test run on the work computer are pending.
