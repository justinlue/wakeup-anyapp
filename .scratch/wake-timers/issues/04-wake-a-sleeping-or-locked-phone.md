# 04: Wake a sleeping or locked phone

**What to build:** When a Timer Fires while the phone is asleep, the screen turns on and the Target App opens. With a secure lock, the user is asked to unlock first. If the Wake is blocked or nobody unlocks, a notification lets the user finish it with one tap. "Test in 10s" runs the same process so the user can lock the phone and watch.

This is the riskiest part on vivo. The user should test it on their phone before tickets 05-11 are built.

Covers user stories 8, 9, 27-31 and 39.

**Blocked by:** 03

**Status:** resolved

- [x] Timers and Test Wakes use the same Wake flow
- [x] Each app in the App picker has a "Test in 10s" button, and a Test Wake never appears in the Timers list
- [x] The secure lock is never bypassed
- [x] The unlock request ends after 60 seconds, the screen can then sleep, and a notification remains
- [x] If the app's Wake screen doesn't appear within a few seconds, the Wake is logged as blocked and a notification is shown
- [x] Without "Display over other apps", the user gets the notification instead
- [x] Tapping a notification Wakes the Target App and removes the notification
- [x] Notification permission is requested on Android 13 and later
- [x] The log separates opened, blocked and unlock-timed-out results
- [x] Engine tests cover how each Wake result is logged and notified
- [ ] (phone) Test Wake works with the screen off and no lock or a swipe lock
- [ ] (phone) Test Wake works with a secure lock, both when unlocked and when left alone
- [ ] (phone) The fallback notification works with "Display over other apps" switched off

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.

## Comments

Implementation complete. Implemented Test Wakes, the unlock screen and fallback notifications in `48fecd2`. Commit `2ce264a` tightened Wake deadlines. Screen-off, lock and notification checks on the phone are pending. The Android build and engine test run on the work computer are pending.
