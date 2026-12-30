# Wakeup Assistant

Choose a Target App to bring to the foreground now or when a Timer Fires.
This version is unbuilt and unverified on a phone. The checks below describe
expected behaviour.

**Known limits** — A secure lock always requires you to unlock. Force-stopping
Wakeup Assistant stops Timers and removes their alarms until you reopen it.
Work-profile apps and cloned apps are unsupported. Choose a personal-profile
app with a launcher icon.

## Build on the work computer

Open the repository root in Android Studio. Set **Gradle JDK** to JDK 21 and
use the included Gradle 8.7 wrapper. The project needs Android SDK Platform 35
and Build Tools 35.0.0. The first sync or build may need internet access for
Gradle, plugins and dependencies. For PowerShell, set `JAVA_HOME` to JDK 21.
If Studio hasn't set `sdk.dir` in `local.properties`, set `ANDROID_HOME`
to the SDK directory.

Sync the project. On a phone with Android 5.0 (API 21) or newer, enable USB
debugging in Developer options, connect via USB and authorise the work computer.
Select the phone and the **app** configuration in Studio and click **Run** to
install and open Wakeup Assistant. For a debug APK, run
`.\gradlew.bat :app:assembleDebug` from PowerShell in the project root.
Find the APK under `app/build/outputs/apk/debug/`.

Run the Timer engine JUnit tests from the same directory with
`.\gradlew.bat :app:testDebugUnitTest`. No phone or emulator is needed.
The report is in
`app/build/reports/tests/testDebugUnitTest/index.html`.

## Set up the phone

Open **Setup and log** from **Timers** or tap **Setup incomplete**.
Use **Open settings** on each applicable row. Return to check that **Action
needed** changes to **Ready**. If a shortcut takes you to app info or fails,
start at **Settings → Apps → Wakeup Assistant** or follow the paths below.
Menu names vary by phone.

| Android setting | What to allow for Wakeup Assistant |
| --- | --- |
| Display over other apps (Android 6+) | Select the app and allow display over other apps for background Wakes. |
| Exact alarms (Android 12 and 12L) | Allow alarms and reminders. Android 13+ grants this app exact alarm access automatically. |
| Notifications | Allow notifications, including **Wake reminders** if listed. If using Keep Alive, allow its channel too. Accept the permission prompt on Android 13+. |
| Battery optimisation (Android 6+) | Show all apps, select Wakeup Assistant and choose **Don’t optimise**. |

On vivo, check each switch yourself before selecting **Mark as done**.
Wakeup Assistant cannot read these four switches.

- **Autostart** — Turn on Wakeup Assistant in **Settings → Apps → Special app
  access → Autostart** or look in **i Manager → App manager**.
- **Background pop-ups** — In **Settings → Apps → Wakeup Assistant →
  Permissions → Other permissions**, allow pop-up windows in the background.
- **Lock-screen display** — In the same **Other permissions** menu, allow
  display on the lock screen.
- **Background power use** — In **Settings → Battery → Background power
  consumption management**, allow high background power use for Wakeup Assistant.

On Xiaomi (MIUI and HyperOS), the background pop-up switch is separate from
**Display over other apps** and is the usual reason a scheduled Wake only
turns on the screen without bringing the Target App forward. Check each
switch yourself before selecting **Mark as done**.

- **Autostart** — In **Settings → Apps → Manage apps → Wakeup Assistant**
  turn on Autostart, or use **Security → Permission settings → Autostart**.
- **Background pop-ups** — In **Settings → Apps → Manage apps → Wakeup
  Assistant → Permissions** (or **Security → Permission settings**), allow
  background pop-ups. Without it the Wake screen appears and lights the
  display, but opening the Target App is silently blocked.
- **Lock-screen display** — In the same Permissions screen, allow display on
  the lock screen. You still need to unlock a secure phone.
- **Battery saver** — In **Settings → Apps → Manage apps → Wakeup Assistant →
  Battery saver**, choose **No restrictions**.

Check that the banner disappears when all rows are ready. Leave **Keep Alive**
on for the first run. It reduces the risk of vivo stopping the app.

## Manual checks on the phone

### App picker and Manual Wake

- Tap **Choose app to wake** on **Timers** to open the App picker.
- Open the App picker and type while apps load. Check that launcher apps
  appear once each with names and icons, and that a package without a launcher
  icon is absent.
- Search for part of a name in a different case. Try a name with no matches,
  then clear the query and check that the full list returns.
- Tap **Wake now** for a closed app. Navigate inside it, switch back to
  Wakeup Assistant and tap **Wake now** again. Check whether the app returns
  to the same screen. Record whether vivo asks for confirmation when one
  app opens another, both here and during a scheduled Wake.
- For a Target App with separate launcher and app info screens, check that
  **Wake now** goes to the same screen as tapping its launcher icon.
- Repeat in light and dark mode. Check that the search field and buttons stay
  clear of the system bars and keyboard.

### Updating over saved Timers

- On the previous version, save a labelled Repeating Timer with **Vibrate
  and sound**, selected weekdays, a past time and a future time entered twice.
  Leave some rows unchecked. Note **Next fire**. Also save an off Timer,
  a One-time Timer and an active Countdown.
- Update in place without clearing data. Check each Target App, on/off state,
  label, alert and weekday selection. The repeating times should appear in
  order, with the duplicate shown once. Check that **Next fire** is unchanged
  and that each active Timer Fires once at its pending time. Reopen and
  verify the settings again.
- Repeat the update from a version with only one clock time per Timer.
  Check that its Repeating Timer keeps that time and its next Fire.

### Managing Timers

From **Timers**, tap **Choose app to wake**, then **Add timer** next to
the Target App. Choose the Timer type, enter the time and tap **Save timer**.

- Label a Countdown and switch it off. Wait past its end, then switch it
  back on. Verify that the full duration starts again. Edit it halfway
  through, change the app and save. Check for a full restart in the same row.
- Edit an off Timer into a Repeating timer. Select weekdays, rotate the
  phone and verify that the selections survive. Save and check it is on.
  Switch it and a One-time timer off and back on after their chosen time.
  Check that each shows the next valid date.
- Check that a new Timer is silent. Enable **Vibrate and sound** and
  confirm one vibration and one notification sound when it Fires. Repeat
  in vibrate mode and then silent mode. Expect only vibration, then neither.
- Set two One-time timers for different apps at the same minute. Cancel
  the warning and check nothing was added. Retry and choose **Save anyway**.
  Check the Event Log and the foreground app, both unlocked and after
  unlocking. The older Timer should Wake first and the newer app stay in
  front, even after editing the older Timer.
- Set a Repeating timer for one app and choose a future range such as
  18:31–18:40 with a count of 1. For a different app, choose 18:40–18:50
  on the same day. Check that **Save timer** warns they may fire in the
  same minute. Cancel and check only the first Timer is listed. Retry,
  choose **Save anyway** and check both are on.

### Clock times and weekdays

- Choose **Add timer** for a Target App. Set a **One-time timer** for two
  minutes ahead and tap **Save timer**. Check the time and date in **Timers**,
  then check that the app comes forward once and the Timer stays listed as
  **Off**. Choose an earlier time and check that **Next fire** is tomorrow.
- Set a **Repeating timer** with no days. Check the validation message, select
  only today and set a time two minutes ahead. Reopen the app and check the
  selected weekday. After the Wake, check that **Next fire** is a week away.
- Start a new **Repeating timer**. All six rows should show the current time
  at both ends and a blank, disabled count. Enable several rows, enter
  different times and counts, and uncheck one. Rotate the phone. Check each
  row keeps its own checkbox, times and count, including the disabled row.
- Before 18:31, save 18:31–18:40 with count 3 for today and enable **Vibrate
  and sound**. Check the list shows **18:31–18:40 ×3** and an exact **Next
  fire**. Check the Event Log for three distinct minutes in that range and
  listen for an alert at each one. The next Fire should advance after each.
- At 18:35, save 18:31–18:40 with count 3 and all days selected. Reopen
  the app and check **Next fire** stays the same. Expect three Fires from
  18:36 through 18:40. Reopen after the third and check tomorrow is next.
  Switching on or saving even a label change starts the count again.
- At 18:39, try the same range with a second row set to 19:00. Check
  **Next fire** stays at 19:00 today after reopening. The first range
  should resume with all three Fires tomorrow.
- Try a blank count for one random Fire. Make both ends equal after entering
  a count of 3. The count should grey out, the list should show only that
  time, and the Timer should Fire once.
- Try saving each of these separately with a day selected. Check that the
  message explains the problem each time. Try an end before the start, a
  count of 0, a count of 11 for 18:31–18:40 (maximum 10), and two rows
  sharing 18:40. Also try two identical fixed times in the same Timer.
- Try all seven days. Check that weekday names follow the phone language and
  that the picker, chosen time and **Next fire** follow the 12/24-hour setting.
- When upgrading from the Countdown-only version, keep an active Countdown.
  Verify it is still listed and Fires once at its original time.

### Screen on, asleep and locked

- Tap **Test in 10s**, switch to another app and leave the screen on and
  unlocked. Check that the Target App comes forward after ten seconds.
- With no lock, choose **Test in 10s** in the App picker and turn off the
  screen. Check the display wakes and the Target App appears. Repeat with a
  swipe lock. Confirm no Test Wake was added to **Timers**.
- With a PIN, pattern or password, check that Android requires an unlock
  before the Target App appears. Repeat with a real Countdown and leave the
  phone locked. After 60 seconds the Wake screen should close, the display
  should be free to sleep and a notification should remain. Tap it and
  unlock to check that the Target App comes to the foreground.
- Schedule two different apps 59 seconds apart. Leave the phone locked
  until 70 seconds after the first Fire. Only the first Wake should time
  out. Unlock and check that only the second app comes forward. Repeat
  without unlocking and check the second timeout occurs a minute after
  its own Fire.

### Keep Alive and a long Countdown

- Start with all Timers off. Save two Countdowns and check for one silent
  ongoing notification showing the earlier deadline. Tap it to return to
  the app. Disable the earlier Timer and check that the notification updates.
- On Android 8+, block only the **Keep Alive** notification channel in
  Android settings. Return to **Setup and log** and check that **Notifications**
  shows **Action needed**. Switch Keep Alive off and back on. The row should
  immediately change to **Ready** and then **Action needed**. Restore the
  channel and check that the row returns to **Ready**.
- Turn **Keep Alive** off in **Setup and log**. Check the notification
  disappears and the remaining Timer still Fires. Turn Keep Alive back on.
  Check that the notification disappears whenever the last Timer turns off.
  If the phone refuses to start Keep Alive, check for a log entry and verify
  the Timer is still scheduled.
- With Keep Alive on, set a **Countdown of at least 30 minutes**. Note the
  deadline, turn the screen off and leave the phone untouched until it Fires.
  Check for the Target App or unlock request, then compare the deadline with
  the delivery time in the Event Log.

### Permissions switched off

Change one setting at a time and restore it after each check. For Android
rows, check for the banner and **Action needed** on return. For each vivo
row, clear **Mark as done** yourself and check the banner reappears. Confirm
the row again after restoring the switch. Record any unavailable settings.

| Setting to disable | Check |
| --- | --- |
| Display over other apps | Try **Test in 10s** and go Home. Expect a notification only. Tap it, unlock if prompted and check the Target App appears and the notification clears. |
| Exact alarms (Android 12/12L) | Revoke alarms and reminders while a future Timer is on. Reopen the app and check the Event Log for a scheduling failure. Restore access before the deadline and check the Timer Fires. |
| Notifications | Let a secure unlock time out. Check for a timeout in the log and no retry notification. Repeat with only **Wake reminders** disabled if available. |
| Battery optimisation exemption | Choose **Optimise** and repeat the long screen-off check. Record any delay or missed Wake. |
| vivo Autostart | Restart with a 10-minute Countdown and unlock without opening the app. Record whether Keep Alive and the Timer resume. |
| vivo Background pop-ups | Leave overlay access on and go Home during **Test in 10s**. If vivo silently blocks the Wake screen, look for a blocked entry and retry notification after about four seconds. |
| vivo Lock-screen display | Repeat **Test in 10s** while locked. Record whether the screen wakes, an unlock prompt appears or a notification remains. |
| vivo Background power use | Restrict background power and repeat the long screen-off check. Compare delivery with the original run. |
| Xiaomi Autostart | Restart with a 10-minute Countdown and unlock without opening the app. Record whether Keep Alive and the Timer resume. |
| Xiaomi Background pop-ups | Leave Display over other apps and Autostart on and go Home during **Test in 10s**. If the screen lights but the Target App does not appear, check the Event Log for a Wake request and allow background pop-ups. |
| Xiaomi Lock-screen display | Repeat **Test in 10s** while locked. Record whether the screen wakes, an unlock prompt appears or a notification remains. |
| Xiaomi Battery saver | Choose No restrictions and repeat the long screen-off check. Compare delivery with the original run. |

### Missing Target Apps

- Use a disposable app you can reinstall without losing important data.
  Set a Repeating Timer for a few minutes ahead, uninstall the Target App
  and return to **Timers**. Check its name and **App not installed** remain.
  At Fire time expect a failure notification and log entry, no Wake screen
  and a new **Next fire** date.
- Reinstall the same app and reopen **Timers**. The warning should clear
  and the next occurrence should work without editing. If possible, repeat
  with a disabled app or one whose launcher icon is removed. Check for an
  unavailable warning and no crash, then restore the app.

### Countdowns and Event Log

- From **Timers**, tap **Choose app to wake** and select **Add timer**
  for a Target App. Choose **Countdown**.
  Check that 4 seconds and 24 hours plus 1 second show an error. Try 5 seconds
  and 24 hours. Grant the requested permissions and retry **Save timer**.
- Set two Countdowns for different apps, first 1 minute 30 seconds and then
  1 minute.
  Close and reopen Wakeup Assistant. Check creation order and **Next fire**
  times. Delete the 60-second Countdown and use another app with the phone
  unlocked. Only the 90-second Countdown should Wake its Target App.
  Check that it stays in **Timers** marked **Off**.
- Try **Wake now**, then reopen **Setup and log**. Check for set, deleted,
  fired and Wake request entries, newest first. Verify the Target App,
  timestamps to the second and delivery lateness for each Fire. Tap
  **Copy event log** and paste into a notes app. Check that the phone model,
  Android version and entries match the device and log.

### Restarts, clock changes and Missed Timers

When clocks jump forward, skipped minutes move to the first valid minute.
If several picks for one Timer coincide there, it Fires once, with one
Wake and at most one alert.

- Set a daily Time Range with three Fires spread over an hour. After the
  first Fire, note **Next fire** and restart the phone before that minute.
  Unlock and check the same minute is still shown. Switch to a time zone
  one hour west, staying on the same date. Check **Next fire** keeps its
  local clock time and only the two remaining Fires occur. Restore the
  automatic time zone.
- Set a daily range of five consecutive minutes with a count of five.
  Leave the phone off through the first three minutes and unlock halfway
  through the fourth. Check for one Missed Timer notification, a Wake for
  the fourth minute and another at the fifth. Check the Event Log for
  extra Wakes.
- Allow autostart on vivo and enable notifications and Keep Alive. Set a
  10-minute Countdown, restart the phone, then unlock without reopening
  Wakeup Assistant. Check the ongoing notification returns and the Countdown
  Fires at the original deadline, including time spent powered off.
- Repeat with a short Countdown, leaving the phone off until more than a
  minute after the deadline. After unlocking, check for a single Missed Timer
  notification, an Event Log entry and an **Off** row. The Target App should
  open only when you tap the notification.
- Set a future One-time Timer, a Repeating Timer and a Countdown. Change
  the time zone and adjust the clock. Check the clock Timers keep their
  local times and the Countdown keeps its real remaining duration. Restore
  automatic time and zone settings after testing.
- At 08:00 UTC, set a One-time and a daily Timer for 07:30. Switch to
  UTC−02:00. Check that both show 07:30 today. After they Fire, roll
  the clock back to 06:00. The daily Timer should still show tomorrow.
- Force-stop the app across a scheduled occurrence. Reopen it over a minute
  late and check the missed notification and the next selected repeat day.
  Reopen again to check for duplicates. Update the app in place with a future
  Timer and check it still Fires.

## Report a problem

Open **Setup and log → Copy event log** soon after the failure. The Event Log
keeps the latest 200 events on the phone. Paste the copy into your report and
review app names and identifiers before sharing. Compare blocked and timeout
entries with **Asked Android to open the app**. That entry confirms the request
only. Include what actually appeared on screen.

Include the phone model and Android version from the copy, vivo or Xiaomi software
version, app build or commit, Target App, steps to reproduce, Timer type,
expected and actual times with time zone, lock and screen state, Keep Alive
and permission settings, and any prompts or notifications.
