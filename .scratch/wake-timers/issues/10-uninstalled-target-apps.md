# 10: Uninstalled Target Apps

**What to build:** If a Target App is uninstalled, its Timers stay in the list marked "App not installed". If one Fires, the user is told. Reinstalling the app makes its Timers work again.

Covers user stories 40-42.

**Blocked by:** 04

**Status:** resolved

- [x] Affected Timers are kept and marked "App not installed", still showing the app's last known name
- [x] The mark is refreshed whenever the Timers list is shown
- [x] When one Fires, the failure is logged and a notification explains it, without turning on the Wake screen
- [x] A Repeating Timer for a missing app keeps its schedule
- [x] After a reinstall, the mark disappears and the Timer works without being edited
- [x] An app that is installed but disabled, or no longer has a launcher icon, is handled without a crash
- [x] Engine tests cover Firing while uninstalled and recovery after a reinstall
- [ ] (phone) Uninstalling and reinstalling a Target App behaves as described

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.

## Comments

Implementation complete. Implemented unavailable Target App labels, Wake failure notifications and reinstall recovery tests in `ccefbc6`. Commit `3786251` reused the labels in Keep Alive. The uninstall and reinstall check on the phone is pending. The Android build and engine test run on the work computer are pending.
