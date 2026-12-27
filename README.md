# Wakeup Assistant

## Build on the work computer

Open the repository root in Android Studio. Set **Gradle JDK** to JDK 21 and
use the included Gradle 8.7 wrapper. The project needs Android SDK Platform 35
and Build Tools 35.0.0. Sync the project, select the **app** configuration and
run on a phone with Android 5.0 (API 21) or newer. For a debug APK, run
`.\gradlew.bat :app:assembleDebug` from PowerShell in the project root.
Find the APK under `app/build/outputs/apk/debug/`.

## Manual checks on the phone

- Open the App picker and type while apps load. Check that launcher apps
  appear once each with names and icons, and that a package without a launcher
  icon is absent.
- Search for part of a name in a different case. Try a name with no matches,
  then clear the query and check that the full list returns.
- Tap **Wake now** for a closed app. Navigate inside it, switch back to
  Wakeup Assistant and tap **Wake now** again. Check whether the app returns
  to the same screen and note any phone confirmation prompt.
- Repeat in light and dark mode. Check that the search field and buttons stay
  clear of the system bars and keyboard.
