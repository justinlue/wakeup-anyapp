# Wakeup Assistant

An Android app that brings a chosen app on the phone to the foreground, either on demand or at a set time.

## Language

**Target App**:
An installed app with a launcher icon that the user has chosen to be woken.
_Avoid_: Client app, package, any app

**Wake**:
Bringing a Target App to the foreground, whether it was running or not, and turning the screen on first if the phone is asleep. It never bypasses a secure lock.
_Avoid_: Launch, start, open

**Timer**:
A user-defined rule that Wakes one Target App at a set time. It is a Countdown, a One-time Timer or a Repeating Timer.
_Avoid_: Alarm, schedule, task, reminder

**Countdown**:
A Timer that fires once after a chosen duration.
_Avoid_: Delay, stopwatch

**One-time Timer**:
A Timer that fires once at a chosen clock time.
_Avoid_: Single alarm

**Repeating Timer**:
A Timer that Fires within up to six Time Ranges on selected days of the week.
_Avoid_: Recurring alarm, daily timer

**Time Range**:
A start time, an end time and the number of times a Repeating Timer Fires between them, at random minutes picked anew for each selected day. When the start and end are the same, it Fires once at that time.
_Avoid_: Segment, time slot, window, period

**Fire**:
The moment a Timer reaches its set time and attempts its Wake.
_Avoid_: Trigger, ring, go off

**Missed Timer**:
A Timer that did not Fire within 60 seconds of its set time, for example because the phone was off or the app had been stopped. It is reported to the user, never Woken late automatically.
_Avoid_: Failed timer, expired timer

**Manual Wake**:
A Wake the user starts directly, without a Timer.
_Avoid_: Quick launch, instant timer

**Test Wake**:
A Wake that runs ten seconds after the user asks for it, so the locked-phone behaviour can be checked. It is not a Timer.
_Avoid_: Trial timer, demo

**Keep Alive**:
The state in which the app shows a permanent notification while any Timer is on, to make the phone less likely to stop it.
_Avoid_: Background mode, daemon

**Event Log**:
The on-phone record of when Timers were set, Fired, blocked or missed.
_Avoid_: History, debug log
