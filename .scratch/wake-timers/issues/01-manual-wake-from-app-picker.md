# 01: Manual Wake from the App picker

**What to build:** The user opens the project in Android Studio on their work computer, runs it, sees every app that has a launcher icon, searches by name and taps "Wake now" to bring one to the front. This is a Manual Wake, and it proves the toolchain before much code exists.

Covers user stories 1-7, 61, 63 and 64.

**Blocked by:** None (can start immediately)

**Status:** resolved

- [x] The project uses the toolchain versions listed in the spec and includes the reference kit's Gradle wrapper
- [x] The kit's NDK/CMake setup, DKDSDK archive, private Maven settings and credentials are not copied
- [x] The list shows the icon and name of each launcher app and leaves out apps without a launcher icon
- [x] Launcher apps are found without requesting access to every installed package
- [x] Search filters the list by name, and an empty result shows a message
- [x] The list loads without freezing the screen
- [x] All visible text is in resource files, and the app follows light and dark mode
- [x] A short README section explains how to open and build the project
- [ ] (build) The project syncs, builds and installs from the work computer
- [ ] (phone) "Wake now" opens an app that isn't running, and returns a running app to where it was left

Spec: `../spec.md`. Do not start coding without the user's explicit permission. Criteria marked (phone) or (build) can only be ticked after the user has checked them on their work computer or phone.

## Comments

Implementation complete. Implemented Manual Wake in `d6eb53f` and updated launcher requests in `ade2cc3`. Build and installation checks on the work computer and both Wake checks on the phone are pending.
