# 03: Save or switch on partway through a range

> **Coding gate:** do not start coding without the user's explicit go-ahead. The status means the ticket is complete, not that permission was given.

**What to build:** Saving or switching on a Repeating Timer partway through a range fits the whole count into the minutes left today. If it doesn't fit, that range starts on the next selected day.

Covers user stories 13 (reopening the app) and 15–17.

**Blocked by:** 02

**Status:** resolved

- [x] At 18:35, 18:31–18:40 with a count of 3 Fires three times today, all after 18:35
- [x] At 18:39, the same range doesn't Fire today and Fires three times on the next selected day
- [x] Each range is decided separately, so a later range still Fires today when an earlier one no longer fits
- [x] Switching a Timer on works the same way as saving it
- [x] Any saved edit, even only the label, picks again and restarts that day's count
- [x] Reopening the app never changes minutes already picked and never adds Fires to a day that is finished or was left out
- [x] Engine tests cover each case above
- [x] The README checklist covers saving partway through a range

**Note:** Timers are rechecked every time the app opens, and that check currently looks for an earlier time today. With random minutes it must not pick again for today unless the clock or time zone has really moved back (see 04).

## Comments

Implementation complete. Implemented full-count scheduling for each range on save or enable in `cc847cc`. Reopening the app preserves existing picks.

The checks above record implementation only. The app is unbuilt and the engine tests have not run. Ticket 06 covers the work computer build, engine tests and vivo phone checks.
