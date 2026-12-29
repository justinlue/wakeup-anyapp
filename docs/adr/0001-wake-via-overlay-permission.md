# Wake Target Apps through the "Display over other apps" permission

Since Android 10, an app in the background generally cannot open another app, which is exactly what a Timer must do when it Fires. We rely on the user granting "Display over other apps" (`SYSTEM_ALERT_WINDOW`), which Android documents as an exception to that restriction, and fall back to a notification the user taps when it is not granted.

## Considered Options

- **Accessibility service**: rejected. It grants far more access than this app needs, such as reading the screen.
- **Notification only**: rejected as the main path because every Wake would need a tap. Kept as the fallback.

## Consequences

- The user must grant the permission by hand, so the app needs a setup checklist.
- vivo and Xiaomi phones have their own switches for background pop-ups, lock-screen display and autostart. These can block a Wake even when this permission is granted, so the checklist must cover them too. On Xiaomi the background pop-up switch is separate from the overlay permission, and without it a scheduled Wake turns the screen on but does not bring the Target App forward.
- A secure lock is never bypassed. The user still has to unlock the phone.
