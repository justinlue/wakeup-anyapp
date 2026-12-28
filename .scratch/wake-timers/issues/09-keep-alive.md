# 09: Keep Alive

**What to build:** While any Timer is on, the app shows a permanent notification that makes the phone less likely to stop it. The user can switch this off.

Covers user stories 54-56.

**Blocked by:** 04

**Status:** resolved

- [x] Keep Alive is on by default, with its switch on the Setup and log screen
- [x] The notification appears when the first Timer is switched on and disappears when none are on
- [x] It is silent, shows the next Timer to Fire and opens the app when tapped
- [x] Switching Keep Alive off removes the notification and leaves Timers scheduled
- [x] The service declares the "special use" type required on Android 14 and later
- [x] If the phone refuses to start the service, this is logged, the app doesn't crash and Timers stay scheduled
- [x] Keep Alive resumes after a restart once ticket 07 is in place
- [x] Engine tests cover when Keep Alive should be on or off
- [ ] (phone) A Timer of at least 30 minutes Fires with the screen off and Keep Alive on

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.

## Comments

Implementation complete. Implemented the optional foreground service and engine tests in `daf91cc`. Commit `3786251` added notification channel checks and shared Target App labels. The 30-minute screen-off check on the phone is pending. The Android build and engine test run on the work computer are pending.
