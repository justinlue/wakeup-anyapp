# 05: One-time and Repeating Timers

**What to build:** The user can also set a Timer for a clock time, either once at its next occurrence or repeating on chosen days of the week.

Covers user stories 12, 13 and 25.

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] The user can choose between Countdown, One-time Timer and Repeating Timer when adding a Timer
- [ ] A One-time Timer uses the next occurrence of its time, today or tomorrow, and switches off after Firing
- [ ] A Repeating Timer needs at least one day and is refused with a clear message without one
- [ ] A Repeating Timer stays on after Firing and schedules its next chosen day
- [ ] The Timers list shows the kind, time, days and next Fire time
- [ ] Times and day names follow the phone's 12/24-hour and language settings
- [ ] A clock time skipped by daylight saving moves to the next valid time, and one that occurs twice Fires once
- [ ] Engine tests cover midnight, week boundaries, a single chosen day, all seven days and daylight saving
- [ ] (phone) A One-time Timer and a Repeating Timer each Wake their Target App

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.
