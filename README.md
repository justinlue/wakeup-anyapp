# Wakeup Assistant

## Build on the work computer

Open the repository root in Android Studio. Set **Gradle JDK** to JDK 21 and
use the included Gradle 8.7 wrapper. The project needs Android SDK Platform 35
and Build Tools 35.0.0. Sync the project, select the **app** configuration and
run on a phone with Android 5.0 (API 21) or newer. For a debug APK, run
`.\gradlew.bat :app:assembleDebug` from PowerShell in the project root.
Find the APK under `app/build/outputs/apk/debug/`.

Run the Timer engine JUnit tests from the same directory with
`.\gradlew.bat :app:testDebugUnitTest`. The report is in
`app/build/reports/tests/testDebugUnitTest/index.html`.

## Manual checks on the phone

- Open the App picker and type while apps load. Check that launcher apps
  appear once each with names and icons, and that a package without a launcher
  icon is absent.
- Search for part of a name in a different case. Try a name with no matches,
  then clear the query and check that the full list returns.
- Tap **Wake now** for a closed app. Navigate inside it, switch back to
  Wakeup Assistant and tap **Wake now** again. Check whether the app returns
  to the same screen and note any phone confirmation prompt.
- For a Target App with separate launcher and app info screens, check that
  **Wake now** goes to the same screen as tapping its launcher icon.
- Repeat in light and dark mode. Check that the search field and buttons stay
  clear of the system bars and keyboard.

### Managing Timers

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

### Clock times and weekdays

- Choose **Add timer** for a Target App. Set a **One-time timer** for two
  minutes ahead and tap **Save timer**. Check the time and date in **Timers**,
  then check that the app comes forward once and the Timer stays listed as
  **Off**. Choose an earlier time and check that **Next fire** is tomorrow.
- Set a **Repeating timer** with no days. Check the validation message, select
  only today and set a time two minutes ahead. Reopen the app and check the
  selected weekday. After the Wake, check that **Next fire** is a week away.
- Try all seven days. Check that weekday names follow the phone language and
  that the picker, chosen time and **Next fire** follow the 12/24-hour setting.
- When upgrading from the Countdown-only version, keep an active Countdown.
  Verify it is still listed and Fires once at its original time.

### Sleeping or locked phone

- Allow notifications when prompted on Android 13 or later. In system settings
  allow **Display over other apps** and, on Android 12, **Alarms and reminders**
  for Wakeup Assistant. On vivo check the background pop-up and lock-screen
  display switches if the Wake screen never appears.
- With no lock, choose **Test in 10s** in the App picker and turn off the
  screen. Check the display wakes and the Target App appears. Repeat with a
  swipe lock. Confirm no Test Wake was added to **Timers**.
- With a PIN, pattern or password, check that Android requires an unlock
  before the Target App appears. Repeat with a real Countdown and leave the
  phone locked. After 60 seconds the Wake screen should close, the display
  should be free to sleep and a notification should remain.
- Schedule two different apps 59 seconds apart. Leave the phone locked
  until 70 seconds after the first Fire. Only the first Wake should time
  out. Unlock and check that only the second app comes forward. Repeat
  without unlocking and check the second timeout occurs a minute after
  its own Fire.
- Turn off **Display over other apps** and repeat **Test in 10s**. Expect
  only a notification. Tap it, unlock if prompted and check the Target App
  appears and the notification clears. Restore the permission.
- Where possible, block background pop-ups on vivo while leaving overlay
  access on. Check for a notification after about four seconds. Compare
  **Setup and log** entries for blocked, unlock timeout and successful
  requests. A request means Android was asked to open the app.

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

- Allow autostart on vivo and enable notifications. Set a 10-minute Countdown,
  restart the phone, then unlock without reopening Wakeup Assistant. Check it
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
- On Android 12, revoke alarms and reminders while a Timer is on. Reopen
  the app and check the Event Log for a scheduling failure. Grant access
  again and verify the future alarm is restored.
