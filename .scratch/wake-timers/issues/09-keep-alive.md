# 09: Keep Alive

**What to build:** While any Timer is on, the app shows a permanent notification that makes the phone less likely to stop it. The user can switch this off.

Covers user stories 54-56.

**Blocked by:** 04

**Status:** ready-for-agent

- [ ] Keep Alive is on by default, with its switch on the Setup and log screen
- [ ] The notification appears when the first Timer is switched on and disappears when none are on
- [ ] It is silent, shows the next Timer to Fire and opens the app when tapped
- [ ] Switching Keep Alive off removes the notification and leaves Timers scheduled
- [ ] The service declares the "special use" type required on Android 14 and later
- [ ] If the phone refuses to start the service, this is logged, the app doesn't crash and Timers stay scheduled
- [ ] Keep Alive resumes after a restart once ticket 07 is in place
- [ ] Engine tests cover when Keep Alive should be on or off
- [ ] (phone) A Timer of at least 30 minutes Fires with the screen off and Keep Alive on

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.
