# 04: Handle missed Fires, restarts and clock changes

> **Coding gate:** do not start coding without the user's explicit go-ahead. The status means the ticket is complete, not that permission was given.

**What to build:** A day's picked minutes survive restarts and follow local time. Missed Fires are reported and never made up, and the rest of the day carries on.

Covers user stories 13 (restarts) and 26–30.

**Blocked by:** 03

**Status:** ready-for-agent

- [ ] Restarting partway through a range keeps the remaining minutes unchanged
- [ ] A Fire more than 60 seconds late is a Missed Timer and is not made up
- [ ] Several missed Fires of one Timer produce one notification
- [ ] If a later Fire is due and no more than 60 seconds late when the missed ones are found, it still Fires
- [ ] The remaining Fires that day continue after a missed one
- [ ] If the phone was off since before today's minutes were picked, they are picked across the whole range and those already past are skipped
- [ ] After a time zone change, the picked minutes keep their local clock times
- [ ] Turning the clock back never repeats a day on which a Fire was already handled
- [ ] If the local time moves back to before the time of saving, a day that was left out and has had no Fires becomes available again
- [ ] Existing daylight saving, travel and rollback tests still apply
- [ ] Engine tests cover each case above
- [ ] The README checklist covers a restart and a time zone change partway through a range
