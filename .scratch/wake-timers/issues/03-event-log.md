# 03: Event Log

**What to build:** The user opens the Setup and log screen, sees what happened to their Timers and copies it with one button to paste into a bug report.

Covers user stories 57-60.

**Blocked by:** 02

**Status:** resolved

- [x] The log records when Timers are set, deleted and Fired, and the result of each Wake attempt, including Manual Wakes
- [x] Each entry shows the date, the time to the second, the Target App and what happened
- [x] Fired entries include how late the alarm was delivered
- [x] Entries say the app asked Android to open the Target App, not that the Target App worked
- [x] Only the newest 200 events are kept, and they survive closing the app
- [x] The copied text includes the phone model and Android version
- [x] The log is stored only on the phone and never sent anywhere
- [x] Engine tests cover what is logged and the 200-event limit
- [ ] (phone) The copied text pastes correctly into another app

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.

## Comments

Implementation complete. Implemented the Event Log in `9fa07a9` and excluded preferences from device transfers in `ade2cc3`. Pasting the copied log into another app on the phone is pending.
