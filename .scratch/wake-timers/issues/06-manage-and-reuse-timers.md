# 06: Manage and reuse Timers

**What to build:** The user can edit a Timer, switch it off and on, label it and choose vibrate and sound. They are warned when two Timers will Fire at the same moment.

Covers user stories 15, 16, 18, 21-24, 33 and 34.

**Blocked by:** 05

**Status:** ready-for-agent

- [ ] Every part of a Timer can be edited, and saving switches it on
- [ ] Saving an edited Countdown restarts its full duration
- [ ] Switching a Timer off cancels its alarm and keeps the Timer
- [ ] Switching a Countdown on restarts its full duration
- [ ] Switching a One-time or Repeating Timer on uses its next occurrence
- [ ] The optional label is shown in the list
- [ ] Vibrate and sound is off by default, plays once, uses the notification sound and respects silent mode
- [ ] Saving a Timer that shares a Fire time with another switched-on Timer in the next seven days shows a warning, and the user can still save
- [ ] Timers that Fire at the same moment Wake in creation order, so the newest ends up in front
- [ ] Engine tests cover editing, switching, the conflict warning and the Wake order
- [ ] (phone) Vibrate and sound works, including in silent mode
- [ ] (phone) With two Timers at the same moment, the newest Timer's app ends up in front

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.
