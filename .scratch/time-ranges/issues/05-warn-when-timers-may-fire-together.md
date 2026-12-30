# 05: Warn when Timers may Fire at the same minute

> **Coding gate:** do not start coding without the user's explicit go-ahead. The status means the ticket is complete, not that permission was given.

**What to build:** When saving a Timer that could Fire at the same minute as another one on the same day, the user sees a warning and can still save.

Covers user stories 22 and 23.

**Blocked by:** 02

**Status:** resolved

- [x] The warning appears when two switched-on Timers have ranges that share a minute on the same day within the next seven days
- [x] It compares every possible minute, not only those already picked
- [x] A One-time Timer or Countdown is compared using its single Fire time
- [x] Ranges that share no minute, or are on different days, give no warning
- [x] The wording says the Timers "may" Fire at the same time
- [x] **Save anyway** saves the Timer, and cancelling changes nothing
- [x] Engine tests cover each case above
- [x] The README checklist covers two apps with overlapping ranges

## Comments

Implementation complete. Added the seven-day warning for overlapping possible Fire minutes in `023fb1f`, keeping the option to save anyway.

The checks above record implementation only. The app is unbuilt and the engine tests have not run. Ticket 06 covers the work computer build, engine tests and vivo phone checks.
