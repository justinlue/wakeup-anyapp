# 11: README and vivo test checklist

**What to build:** The user can follow one README on their work computer to build the app, set up the vivo and check every behaviour that automated tests can't cover.

Covers user story 62.

**Blocked by:** 06, 07, 08, 09, 10

**Status:** resolved

- [x] Build steps list the required Android SDK, build tools and JDK, and say that a first build may need internet access
- [x] It explains how to run the engine tests and install the app
- [x] vivo setup steps match the in-app checklist
- [x] The manual test checklist covers screen on, screen off, swipe lock, secure lock, unlock timeout, restart, each permission switched off, and a Timer of at least 30 minutes with the screen off
- [x] It includes checking whether vivo asks for confirmation when one app opens another
- [x] It explains how to copy the Event Log and what to include when reporting a problem
- [x] Known limits are stated: secure locks aren't bypassed, force-stopping stops Timers, and work-profile and cloned apps aren't supported
- [x] The README doesn't claim anything was built or tested unless the user has confirmed it
- [x] The workspace index in the parent folder's AGENTS.md has an entry for this project
- [ ] (phone) The user has completed the checklist

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.

## Comments

Implementation complete. Added the work computer instructions and vivo checklist in `d241cfb` and updated notification guidance in `3786251`. Verified the project entry in the parent workspace index. The phone checklist is pending. The Android build and engine test run on the work computer are pending.
