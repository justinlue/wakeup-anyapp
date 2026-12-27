# 11: README and vivo test checklist

**What to build:** The user can follow one README on their work computer to build the app, set up the vivo and check every behaviour that automated tests can't cover.

Covers user story 62.

**Blocked by:** 06, 07, 08, 09, 10

**Status:** ready-for-agent

- [ ] Build steps list the required Android SDK, build tools and JDK, and say that a first build may need internet access
- [ ] It explains how to run the engine tests and install the app
- [ ] vivo setup steps match the in-app checklist
- [ ] The manual test checklist covers screen on, screen off, swipe lock, secure lock, unlock timeout, restart, each permission switched off, and a Timer of at least 30 minutes with the screen off
- [ ] It includes checking whether vivo asks for confirmation when one app opens another
- [ ] It explains how to copy the Event Log and what to include when reporting a problem
- [ ] Known limits are stated: secure locks aren't bypassed, force-stopping stops Timers, and work-profile and cloned apps aren't supported
- [ ] The README doesn't claim anything was built or tested unless the user has confirmed it
- [ ] The workspace index in the parent folder's AGENTS.md has an entry for this project
- [ ] (phone) The user has completed the checklist

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.
