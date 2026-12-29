# Wakeup Assistant: Wake Target Apps on demand and by Timer

Status: ready-for-agent

> **Coding gate:** the user has said not to start coding without their permission. The label means the spec is complete, not that permission was given. Get an explicit go-ahead before writing app code.

Terms in capitals (Target App, Wake, Timer, Fire and so on) are defined in the project glossary.

## Problem Statement

The user wants a chosen app on their Android phone to come to the foreground by itself at a set time, even if that app is not running and the phone is asleep. Android does not offer this. Since Android 10 it also stops background apps from opening other apps, and vivo phones, the first test target, add their own restrictions that can stop a scheduled action without any visible error. When it fails, the user has no easy way to see why.

## Solution

A small Android app in which the user picks any app with a launcher icon and Wakes it, either immediately or with a Timer. A Timer can be a Countdown, a One-time Timer or a Repeating Timer, and several can be on at once.

When a Timer Fires, the screen turns on if needed and the Target App comes to the front. If the phone has a secure lock, the user is asked to unlock first. If the Wake is blocked or missed, a notification lets the user open the Target App with one tap. A setup checklist covers the required permissions and vivo's own switches, and an Event Log records what happened so that problems can be diagnosed.

## User Stories

### Choosing a Target App

1. As a phone user, I want to see every installed app that has a launcher icon, so that I can choose any of them as a Target App.
2. As a phone user, I want to see each app's icon and name, so that I can recognise it quickly.
3. As a phone user, I want to search the list by name, so that I don't have to scroll through everything.
4. As a phone user, I want apps without a launcher icon left out, so that I can't choose something that has no screen to show.

### Manual Wake and Test Wake

5. As a phone user, I want a "Wake now" button for each app, so that I can bring it to the front immediately.
6. As a phone user, I want a Wake to work whether the Target App is in the background or not running, so that I don't have to prepare it first.
7. As a phone user, I want a running Target App to come back where I left it, so that I don't lose my place.
8. As a tester, I want a "Test in 10s" button, so that I can lock the phone and check the whole process.
9. As a tester, I want a Test Wake to behave exactly like a Timer that Fires, so that a passing test tells me something about real Timers.

### Creating and managing Timers

10. As a phone user, I want to create a Countdown in hours, minutes and seconds, so that an app opens after a set duration.
11. As a phone user, I want Countdowns from 5 seconds to 24 hours, so that I can use both short tests and long waits.
12. As a phone user, I want to create a One-time Timer at a clock time, so that an app opens once at the next occurrence of that time.
13. As a phone user, I want to create a Repeating Timer with chosen days of the week, so that an app opens on a regular schedule.
14. As a phone user, I want several Timers on at once, each with its own Target App, so that I can automate more than one thing.
15. As a phone user, I want to give a Timer an optional label, so that I can tell similar Timers apart.
16. As a phone user, I want to edit a Timer, so that I can correct it without starting again.
17. As a phone user, I want to delete a Timer, so that my list stays tidy.
18. As a phone user, I want to switch a Timer off and on, so that I can pause it without losing it.
19. As a phone user, I want to see when each Timer will next Fire, so that I can confirm I set it correctly.
20. As a phone user, I want a Countdown or One-time Timer to stay in the list, switched off, after it Fires, so that I can reuse it.
21. As a phone user, I want switching a Countdown back on to restart its full duration, so that reuse is predictable.
22. As a phone user, I want switching a One-time Timer back on to use the next occurrence of its time, so that it is never set in the past.
23. As a phone user, I want a warning when I save a Timer that will Fire at the same moment as another, so that I know only one app can end up in front.
24. As a phone user, I want to save it anyway, so that the warning doesn't block me.
25. As a phone user, I want invalid input, such as a Repeating Timer with no days, refused with a clear message, so that I can't save a Timer that never Fires.

### When a Timer Fires

26. As a phone user, I want the Target App to come to the front immediately, even while I'm using something else, so that the behaviour is predictable.
27. As a phone user, I want the screen to turn on if the phone is asleep, so that I can see the Target App.
28. As a phone user with no lock or a swipe lock, I want the Target App to open directly, so that I don't have to touch the phone.
29. As a phone user with a secure lock, I want to be asked to unlock and then see the Target App, so that my phone stays protected.
30. As a phone user, I want the unlock request to give up after 60 seconds, so that the screen doesn't stay on and drain the battery.
31. As a phone user, I want a notification to remain when I don't unlock in time, so that I can Wake the app later.
32. As a phone user, I want Timers to be silent by default, so that they don't disturb anyone.
33. As a phone user, I want an optional vibrate-and-sound switch per Timer that plays once, so that I notice the important ones.
34. As a phone user, I want Timers that Fire at the same moment to Wake in the order I created them, so that the newest reliably ends up in front.

### Missed, blocked and failed Wakes

35. As a phone user, I want a Timer delivered up to 60 seconds late to Fire anyway, so that small delays don't matter.
36. As a phone user, I want a Timer that is later than that to be reported as a Missed Timer, so that an app doesn't open at an unexpected time.
37. As a phone user, I want to tap the missed notification to Wake the app, so that I can still act on it.
38. As a phone user, I want a missed Repeating Timer to carry on with its next chosen day, so that one failure doesn't break the schedule.
39. As a phone user, I want a notification I can tap when the phone blocks a Wake, so that I still have a way to reach the Target App.
40. As a phone user, I want Timers for an uninstalled app kept and marked "App not installed", so that I understand why they don't work.
41. As a phone user, I want those Timers to work again after I reinstall the app, so that I don't have to recreate them.
42. As a phone user, I want a notification when a Timer Fires for an app that isn't installed, so that the failure isn't silent.

### Reboots and clock changes

43. As a phone user, I want my Timers restored after a restart, so that I don't have to open the app again.
44. As a phone user, I want Timers to resume after I first unlock the phone following a restart, so that my data stays protected until then.
45. As a phone user, I want time spent switched off to count towards a Countdown, so that it still ends when I expect.
46. As a traveller, I want One-time and Repeating Timers to follow the phone's current local time, so that 07:30 always means 07:30 where I am.
47. As a phone user, I want a Countdown to keep its real remaining duration when the clock or time zone changes, so that a correction doesn't shorten or lengthen it.

### Setup and staying alive

48. As a new user, I want a checklist of required permissions with their current status, so that I know what is left to do.
49. As a new user, I want a button that opens the right settings page for each item, so that I don't have to search for it.
50. As a vivo user, I want steps for autostart, background pop-ups, lock-screen display and background power use, so that the phone doesn't block my Timers.
51. As a vivo user, I want written steps and the app's normal settings page when a shortcut doesn't work on my model, so that I'm never stuck.
52. As a phone user, I want items the app can't check labelled as such, so that I'm not given false confidence.
53. As a phone user, I want a banner on the home screen while setup is incomplete, so that I don't rely on Timers that can't work.
54. As a phone user, I want Keep Alive on by default while any Timer is on, so that the phone is less likely to stop the app.
55. As a phone user, I want to switch Keep Alive off, so that I can avoid the permanent notification if I prefer.
56. As a phone user, I want the permanent notification to disappear when no Timer is on, so that it is only there when it's useful.

### Diagnosing problems

57. As a tester, I want the last 200 events recorded, so that I can see what happened while I wasn't watching.
58. As a tester, I want the Event Log to show when Timers were set, Fired, blocked or missed, so that I can tell a late delivery from a blocked Wake.
59. As a tester, I want to copy the Event Log with one button, so that I can paste it into a bug report.
60. As a privacy-conscious user, I want the Event Log kept only on the phone, so that nothing is shared unless I share it.

### Building and appearance

61. As a developer, I want the project to match the reference kit's toolchain, so that it opens on my work computer without new tools.
62. As a developer, I want a README with build steps, vivo setup and a manual test checklist, so that I can test without guessing.
63. As a phone user, I want the app to follow the phone's light or dark mode, so that it looks at home.
64. As a future translator, I want all visible text in resource files, so that Chinese can be added without code changes.

## Implementation Decisions

### Toolchain

- A new single-module Android app matching the reference digital key kit: Android Gradle Plugin 8.6.1, Gradle 8.7, JDK 21, compile and target SDK 35, minimum SDK 21, build tools 35.0.0, Java 8 source level, XML layouts with ViewBinding, appcompat 1.6.1, material 1.10.0, constraintlayout 2.1.4 and JUnit 4.13.2.
- The kit's Gradle wrapper is copied. Its NDK/CMake setup, DKDSDK archive and private Maven settings, including the credentials, are not.
- App name "Wakeup Assistant", package `com.example.wakeupassistant`, English interface.
- No libraries beyond the kit's. In particular, `java.time` is not used: it needs Android 8 or an extra desugaring library, so date calculations use the older calendar classes.

### Modules

- **Timer engine**: a plain Java module with no Android dependencies, holding every rule about Timers. It is told what happened (a Timer was saved, switched, edited or deleted; an alarm was delivered; the phone restarted; the clock changed; the app was opened) and decides what follows. It reaches the outside world only through small interfaces for the clock, Timer storage, alarm scheduling, waking, notifying, checking installed apps and the Event Log.
- **Android adapters**: thin implementations of those interfaces, with no Timer rules in them.
- **Wake flow**: turns on the screen, asks for the unlock, opens the Target App and reports the outcome. Timers, Manual Wake and Test Wake all use it.
- **Keep Alive service**: shows the permanent notification while the switch is on and any Timer is on.
- **Four screens**: Timers (home), Edit Timer, App picker, and Setup and log.

### Timer rules

- A Timer has an identity, creation order, Target App, kind, duration or clock time, days, optional label, vibrate-and-sound switch, on/off state and next Fire time.
- A Target App is identified by its package.
- A Countdown stores its end both as clock time and as time since boot, plus a way to recognise the current boot. Within one boot, time since boot decides, so clock changes have no effect. After a restart, the clock time decides, so time switched off counts.
- One-time and Repeating Timers are recalculated from local time whenever the clock or time zone changes and after a restart.
- A clock time skipped by daylight saving moves forward to the next valid time. A clock time that occurs twice Fires once.
- Lateness of up to and including 60 seconds Fires. Anything later is a Missed Timer.
- Each occurrence is handled once, even if the phone delivers the alarm twice.
- Two switched-on Timers conflict if they share a Fire time within the next seven days. This produces a warning, not an error.

### Alarms and permissions

- Each Timer uses Android's alarm-clock alarm type, which is exact even in deep sleep. The status bar may show an alarm icon.
- A Repeating Timer schedules only its next occurrence, then schedules the following one when it is handled. Android's own repeating alarms are inexact and are not used.
- Exact alarms use the automatically granted permission on Android 13 and later, and the user-controlled one on Android 12. This is acceptable because the app is not published on Google Play.
- Installed apps are found by declaring interest in launcher apps, not by requesting access to every package.
- "Display over other apps" is what allows a background Wake, as recorded in ADR 0001. Without it, the app falls back to a notification.
- Notification permission is requested on Android 13 and later.
- The Keep Alive service declares the "special use" type required on Android 14 and later. If the phone refuses to start it, the app logs this and Timers stay scheduled.
- Restart handling uses the broadcast sent after the first unlock.
- App data is excluded from Android backup, so Timers aren't restored onto a different phone.

### Wake behaviour

- The Wake flow uses its own short-lived screen that can appear over the lock screen, turn the display on and request the unlock. It opens the Target App once the phone is unlocked, then closes.
- Android and vivo can block a background launch without returning an error. The app therefore checks that its Wake screen actually appeared. If it hasn't within a few seconds, the Wake is logged as blocked and the fallback notification is shown.
- The app can confirm that it asked Android to open the Target App, but not that the Target App then worked properly. The Event Log wording must reflect that.
- vivo's settings shortcuts are undocumented. Each is attempted safely and falls back to the app's normal settings page plus written steps.

### Defaults chosen while writing this spec

These follow from the agreed design but weren't discussed individually:

- The one-off sound uses the phone's notification sound and respects silent mode.
- Several missed occurrences of one Repeating Timer produce one notification, not one per day.
- Saving an edited Timer switches it on. For a Countdown, this restarts the full duration.
- The Timers list is in creation order.
- The copied Event Log includes the phone model and Android version.

## Testing Decisions

- **What makes a good test:** it describes something that happens to the app and checks the visible result: which alarm is scheduled, which app is Woken, which notification is shown, what is logged and what state the Timer is in. It doesn't check internal methods or how the engine is organised.
- **One seam:** all automated tests go through the Timer engine's public interface, with simple in-memory stand-ins for the clock, storage, alarms, waking, notifications, installed apps and Event Log. They are plain JUnit 4 tests that need no phone or emulator.
- **What the engine tests cover:**
  - next Fire time for all three kinds, including midnight, week boundaries and daylight saving
  - lateness at exactly 60 seconds and just beyond it
  - switching off after Firing, and switching back on
  - missed Repeating Timers continuing with their next day
  - restarts, including a Countdown that ended while the phone was off
  - clock and time zone changes for each kind
  - simultaneous Timers: the warning and the Wake order
  - Target App uninstalled and reinstalled
  - duplicate alarm delivery
  - input limits and the 200-event limit
- **What needs the real phone:** the adapters, Wake flow, permissions, Keep Alive and screens are checked with the README's manual checklist. It covers screen on, screen off, swipe lock, secure lock, an unlock that times out, restart, each permission switched off, and a Timer of at least 30 minutes with the screen off.
- **Prior art:** none in this repo. The reference kit has only the default example test, but the same JUnit version and test layout are used.
- The code can't be compiled or tested on the computer where it is written. It must be described as unbuilt until the user has built it on their work computer.

## Out of Scope

- Bypassing a PIN, pattern, password or fingerprint lock.
- Waking background services or apps without a launcher icon.
- Opening a specific page inside a Target App.
- Work-profile apps and cloned copies of apps.
- An accessibility service, root access or device-owner mode.
- A continuously ringing alarm, snooze, or a cancel countdown before a Wake.
- Automatically Waking an app for a Missed Timer.
- Publishing on Google Play.
- A Chinese translation in this version.
- Installing or downloading an Android development environment on this computer.

## Further Notes

- **vivo is the main risk.** Its autostart, background pop-up, lock-screen display and power settings can block a Wake or delete alarms, and the available information about them is unofficial. Keep Alive reduces this risk but can't remove it.
- **Force-stopping deletes alarms.** If the phone or user force-stops the app, nothing can run until the app is next opened. Missed Timers are reported then, not at the time.
- **Possible extra prompt:** some phones may ask for confirmation when one app opens another. This hasn't been checked on vivo and is part of the manual checklist.
- The user's phone model and Android version aren't known yet. They would help when choosing which vivo settings shortcuts to try first.
