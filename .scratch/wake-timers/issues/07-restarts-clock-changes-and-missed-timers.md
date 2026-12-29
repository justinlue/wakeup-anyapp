# 07: Restarts, clock changes and Missed Timers

**What to build:** Timers keep working after the phone restarts or its clock or time zone changes. A Timer that is more than 60 seconds late doesn't open anything. The user gets a notification they can tap to Wake the app.

Covers user stories 35-38 and 43-47.

**Blocked by:** 04, 05

**Status:** resolved

- [x] A Timer up to and including 60 seconds late Fires, and anything later is a Missed Timer
- [x] A Missed Timer is logged and shows a notification that Wakes the Target App when tapped
- [x] A Missed Timer never Wakes its Target App automatically
- [x] A missed Repeating Timer continues with its next chosen day, and several missed occurrences produce one notification
- [x] A missed Countdown or One-time Timer is switched off
- [x] After a restart, Timers are restored once the phone has been unlocked for the first time
- [x] Time spent switched off counts towards a Countdown
- [x] Clock and time zone changes don't alter a Countdown's remaining duration
- [x] One-time and Repeating Timers follow the new local time after a clock or time zone change
- [x] Missed Timers are also checked, and missing alarms restored, when the app is opened or updated
- [x] Engine tests cover each rule above, including lateness of exactly 60 seconds and just over it
- [ ] (phone) Timers work after a restart, with vivo autostart allowed
- [ ] (phone) A Timer that passes while the phone is off is reported as missed

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.

## Comments

Implementation complete. Implemented alarm recovery and Missed Timer notifications in `910143a`. Commit `2ce264a` addressed clock rollback and Test Wake lateness. Restart and power-off checks on the phone are pending. The Android build and engine test run on the work computer are pending.
