# 05: Warn when Timers may Fire at the same minute

> **Coding gate:** do not start coding without the user's explicit go-ahead. The status means the ticket is complete, not that permission was given.

**What to build:** When saving a Timer that could Fire at the same minute as another one on the same day, the user sees a warning and can still save.

Covers user stories 22 and 23.

**Blocked by:** 02

**Status:** ready-for-agent

- [ ] The warning appears when two switched-on Timers have ranges that share a minute on the same day within the next seven days
- [ ] It compares every possible minute, not only those already picked
- [ ] A One-time Timer or Countdown is compared using its single Fire time
- [ ] Ranges that share no minute, or are on different days, give no warning
- [ ] The wording says the Timers "may" Fire at the same time
- [ ] **Save anyway** saves the Timer, and cancelling changes nothing
- [ ] Engine tests cover each case above
- [ ] The README checklist covers two apps with overlapping ranges
