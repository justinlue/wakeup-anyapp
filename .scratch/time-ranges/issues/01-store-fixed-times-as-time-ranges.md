# 01: Store fixed times as Time Ranges

> **Coding gate:** do not start coding without the user's explicit go-ahead. The status means the ticket is complete, not that permission was given.

**What to build:** Groundwork with no visible change. Every clock time of a Repeating Timer is held as a Time Range with the same start and end, and Timers saved by the current version carry over and Fire as before.

Covers user stories 9 and 31.

**Blocked by:** None (can start immediately)

**Status:** ready-for-agent

- [ ] A Repeating Timer holds one to six Time Ranges, kept in start order
- [ ] Timers saved with fixed times, including those from before multiple times were supported, load as ranges with the same start and end
- [ ] A converted Timer keeps its on/off state, label, alert setting, days and pending next Fire
- [ ] Duplicate fixed times in one saved Timer are merged into one range
- [ ] One-time Timers and Countdowns behave exactly as before
- [ ] The edit screen and Timers list look and work as before
- [ ] Existing engine tests are kept, with fixed times expressed as one-minute ranges
- [ ] The README checklist covers updating over a version that has saved Timers
