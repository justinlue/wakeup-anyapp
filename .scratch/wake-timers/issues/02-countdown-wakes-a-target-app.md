# 02: Countdown Wakes a Target App

**What to build:** The user picks a Target App, sets a Countdown and sees it in the Timers list with its next Fire time. While the phone is unlocked, the Target App comes to the front when the Countdown Fires, even if the user is in another app. This ticket introduces the Timer engine described in the spec, which is the single test seam.

Covers user stories 10, 11, 14, 17, 19, 20, 26 and 32.

**Blocked by:** 01

**Status:** resolved

- [x] The Timers list is the home screen, and the App picker is used to choose the Target App
- [x] A Countdown accepts 5 seconds to 24 hours and refuses anything else with a clear message
- [x] Several Countdowns can be on at once, listed in creation order, and each can be deleted
- [x] Deleting a Countdown cancels its alarm
- [x] After Firing, a Countdown stays in the list, switched off
- [x] Alarms use the alarm-clock type, with the exact alarm permissions described in the spec
- [x] The user is sent to grant "Display over other apps" if it is missing, and to allow exact alarms on Android 12 if needed
- [x] The Timer engine has no Android dependencies and reaches the outside world only through small interfaces
- [x] Timers survive closing the app, and app data is excluded from Android backup
- [x] Engine tests cover saving, input limits, Firing, deletion, several Countdowns and duplicate alarm delivery
- [ ] (build) The engine tests pass
- [ ] (phone) A Countdown brings its Target App forward while another app is in use

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.

## Comments

Implementation complete. Implemented Countdowns in `5b36b98` and separated storage in `ade2cc3`. Engine tests on the work computer and foreground launch on an unlocked phone are pending.
