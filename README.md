# Scorekeeper for Light Phone

A simple life counter/scorekeeper for Magic or any game that keeps track of score or health. Inspired by [Lotus](https://lifecounter.app).

## Features

- 2 to 4 players, each facing their own seat with the phone flat on the table, or all facing one way when one person keeps score
- Tap the right side to add 1, the left side to subtract 1. Hold for 10, keep holding to keep going
- Recent changes show next to the score for a few seconds
- Set any starting value from 0 up
- Saves after every tap, keeps the screen on, works offline, never asks for permissions

## Screenshots

<img src="screenshots/1-two-players.png" width="240" alt="Two players, one just took 3 damage" /> <img src="screenshots/2-four-players.png" width="240" alt="Four-player Commander game" /> <img src="screenshots/3-settings.png" width="240" alt="Settings" />

## Installing

Side-load only for now. Scorekeeper isn't in Light's Tool Library yet.

Turn on USB debugging in Android's own settings (**Developer options → USB debugging**), not LightOS's. Then download the APK from [Releases](../../releases) and either drop it on [Light Phone Manager](https://github.com/greghare/light-phone-manager), or run:

```sh
adb install -r scorekeeper-*.apk
```

To update, install the new APK the same way. No need to uninstall first. Uninstalling deletes the saved game.

## Privacy

Everything stays on the phone. No analytics or ads.

## Development

The tool lives in [`tool/`](tool). Everything else is the upstream Light SDK. Needs JDK 17 and the Android SDK (API 36).

```sh
./gradlew :tool:testDebugUnitTest -DlightSdk.toolOnly=true
./gradlew :tool:assembleRelease -DlightSdk.toolOnly=true
```

Unofficial. Not affiliated with Lotus, Wizards of the Coast, or The Light Phone, Inc.
