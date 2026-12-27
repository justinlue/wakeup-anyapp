# 08: Setup checklist with vivo steps

**What to build:** The user sees which permissions and phone settings are still needed, opens the right settings page for each and follows written steps for vivo. The home screen shows a banner until setup is complete.

Covers user stories 48-53.

**Blocked by:** 04

**Status:** ready-for-agent

- [ ] The checklist covers "Display over other apps", exact alarms, notifications and battery optimisation, showing only what applies to the phone's Android version
- [ ] Status refreshes when the user returns from Settings
- [ ] On vivo phones, it adds autostart, background pop-ups, lock-screen display and background power use, each with written steps
- [ ] Items the app can't check are labelled as such, and the user can mark them as done
- [ ] A settings shortcut that doesn't exist or is refused opens the app's normal settings page and never crashes the app
- [ ] The banner appears while any required item is missing or not marked as done, and opens the checklist
- [ ] (phone) Each button opens a useful page on the user's vivo, or falls back correctly

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.
