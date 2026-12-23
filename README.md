# GetOffline Nudge

Privacy-first Android companion for [GetOffline](https://getoffline.tulasianand6.workers.dev/).

## What it does

- Receives reminder settings from GetOffline → Me through the `getoffline://nudge/settings` app link.
- Schedules quiet Android notifications for the first nudge and repeat interval.
- Chooses messages randomly and avoids repeating the previous message.
- Restores the schedule after device restart.
- Includes a user-started 20-minute offline break timer.

## Privacy

- Requests Android notification permission only when nudges are enabled.
- Uses the standard boot-completed broadcast to restore the reminder schedule.
- Does not request Usage Access, Accessibility, overlay, or exact-alarm permissions.
- Does not monitor app usage, read screen-time data, or upload personal data.
- Notifications are silent and have vibration disabled.

## Build

Run the **Build APK** workflow manually, or push changes under `android/` to the `native-nudge` branch. The workflow builds the debug APK and publishes it as a GitHub release.
