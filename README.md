# Scorekeeper for Light Phone

A simple life counter/scorekeeper for Magic or any game that keeps track of score or health. Inspired by [Lotus](https://lifecounter.app).

<p>
  <img src="screenshots/two.png" width="260" alt="Two players, one just took 3 damage">
  <img src="screenshots/four.png" width="260" alt="Four-player Commander game">
  <img src="screenshots/settings.png" width="260" alt="Settings">
</p>

## Features

- 2 to 4 players, each facing their own seat with the phone flat on the table, or all facing one way when one person keeps score
- Tap the right side to add 1, the left side to subtract 1. Hold for 10, keep holding to keep going
- Recent changes show next to the score for a few seconds
- Set any starting value from 0 up
- Saves after every tap, keeps the screen on, works offline, needs no permissions

## Building

Needs JDK 17 and the Android SDK (API 36). The tool is the `:tool` module of this light-sdk fork.

```bash
./gradlew :tool:assembleDebug -DlightSdk.toolOnly=true
adb install -r tool/build/outputs/apk/debug/tool-debug.apk
```

Unofficial. Not affiliated with Lotus, Wizards of the Coast, or The Light Phone, Inc.
