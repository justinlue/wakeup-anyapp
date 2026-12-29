# 08: Setup checklist with vivo steps

**What to build:** The user sees which permissions and phone settings are still needed, opens the right settings page for each and follows written steps for vivo. The home screen shows a banner until setup is complete.

Covers user stories 48-53.

**Blocked by:** 04

**Status:** resolved

- [x] The checklist covers "Display over other apps", exact alarms, notifications and battery optimisation, showing only what applies to the phone's Android version
- [x] Status refreshes when the user returns from Settings
- [x] On vivo phones, it adds autostart, background pop-ups, lock-screen display and background power use, each with written steps
- [x] Items the app can't check are labelled as such, and the user can mark them as done
- [x] A settings shortcut that doesn't exist or is refused opens the app's normal settings page and never crashes the app
- [x] The banner appears while any required item is missing or not marked as done, and opens the checklist
- [ ] (phone) Each button opens a useful page on the user's vivo, or falls back correctly

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.

## Comments

Implementation complete. Implemented the Android and vivo checklist and setup banner in `b052cf1`, combined the checklist with Keep Alive in `1c895d1`, and refined notification and alarm checks in `3786251`. Settings shortcuts and fallbacks still need checking on the vivo. The Android build and engine test run on the work computer are pending.
