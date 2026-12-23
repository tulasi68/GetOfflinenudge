# GetOffline Nudge

Android notification companion for GetOffline.

The Android application source of truth is maintained in [GetOffline](https://github.com/tulasi68/GetOffline/tree/native-nudge/android-companion). This repository builds and publishes the APK from that shared source so the web settings and native reminder behavior stay aligned.

## Privacy and permissions

- Uses Android notifications only.
- Does not request Usage Access, Accessibility, overlay, or screen-monitoring permissions.
- Stores the enabled state and reminder intervals on the device.
- Reminder notifications are quiet by default (no sound or vibration).

## Build

Run the **Build APK** workflow manually. It checks out the Android source from GetOffline, builds the debug APK, and publishes it as a GitHub release.
