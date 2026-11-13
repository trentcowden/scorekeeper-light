# Scorekeeper for Light Phone

A dead-simple life counter for Magic: The Gathering, or a scorekeeper for any game where you count up from 0, on the Light Phone III, built with the [light-sdk](https://github.com/lightphone/light-sdk). Inspired by [Lotus](https://lifecounter.app).

## Features

- 2 to 4 players. Each player gets a section of the screen, turned to face them with the phone flat on the table (2 players face each other; 3 and 4 sit around the sides)
- Tap the right side of your section to add 1 life, the left side to subtract 1. Hold to change by 10, and keep holding to keep going by 10 every half second. A small "+3" / "−20" shows your recent change for a couple of seconds
- Menu button in the center: **Players**, **Starting value** (type any number from 0 up), **Facing** (each player, or all one way for when one person keeps score), and **RESTART**
- Changing players or starting value starts a new game. The game is saved after every tap, so it survives closing the tool
- The screen stays on while the board is showing
- Works offline and needs no permissions

## Building

Needs JDK 17 and 21 and the Android SDK (API 36). This repo is a fork of light-sdk; the tool is the `:tool` module.

```bash
./gradlew :tool:assembleDebug -DlightSdk.toolOnly=true      # build
./gradlew :tool:testDebugUnitTest -DlightSdk.toolOnly=true  # unit tests
adb install -r tool/build/outputs/apk/debug/tool-debug.apk   # sideload
```

For the LightOS emulator, switch `serverPackage` in `tool/lighttool.toml` and build with `-DlightSdk.allowAltServerPackage=true`.

Unofficial, not affiliated with Lotus, Wizards of the Coast or The Light Phone, Inc. The Light SDK's original README is [here](https://github.com/lightphone/light-sdk#readme).
