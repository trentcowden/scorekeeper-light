# AGENTS.md

## What this repo is

Scorekeeper: a life counter for Magic: The Gathering (or any count-up scorekeeper) for the Light Phone III, modeled on [Lotus](https://lifecounter.app). The repo is a **fork of [lightphone/light-sdk](https://github.com/lightphone/light-sdk)** (git remote `upstream`); everything outside `tool/` is the inherited SDK. The tool is the `:tool` Gradle module, package `com.trentcowden.scorekeeper`. Work only in `tool/`. Don't edit `sdk/`, `plugin/` or `gradle/libs.versions.toml`: Light's build server takes only `gradle.properties`, `tool/build.gradle.kts`, `tool/lighttool.toml` and `tool/src/main/`, and builds them on its own stock SDK, so changes elsewhere never ship.

## Commands

Needs JDK 17 and the Android SDK (API 36). Always pass `-DlightSdk.toolOnly=true` so Gradle configures only the tool and the SDK modules it needs.

```bash
./gradlew :tool:assembleDebug -DlightSdk.toolOnly=true        # build
./gradlew :tool:testDebugUnitTest -DlightSdk.toolOnly=true    # unit tests
./gradlew :tool:lintDebug -DlightSdk.toolOnly=true            # lint
adb install -r tool/build/outputs/apk/debug/tool-debug.apk    # sideload
```

CI (`.github/workflows/tool.yml`) runs test + lint + assembleDebug on JDK 17. light-sdk's own release workflows were removed because they fail in a fork.

`tool/lighttool.toml` holds the tool's id, version, permissions (none) and `serverPackage`. For the LightOS emulator, switch `serverPackage` there and build with `-DlightSdk.allowAltServerPackage=true`.

## Releasing

Releases are APKs on GitHub Releases for side-loading. Bump `versionCode` and `versionName` in `tool/lighttool.toml` (`adb install -r` refuses a lower `versionCode`), run the make-tool skill's `check-light-build.sh` (builds the way Light's server does), run `assembleRelease`, install `tool/build/outputs/apk/release/tool-release.apk` on a phone and check it (release builds are minified), then upload it as `scorekeeper-<versionName>.apk` with `gh release create v<versionName>`. Release and debug builds are both signed with the SDK's public `lightsdk-dev` key.

## Architecture

All code is in `tool/src/main/kotlin/com/trentcowden/scorekeeper/`.

- `Game.kt`: immutable game state (player count, starting value, scores) and the pure rules: adjust with clamping, restart, new settings, restoring a saved game. Covered by `GameTest`; keep logic here so it stays testable.
- `GameStore.kt`: process-wide singleton holding the current `Game` and the "Facing" preference, saved to DataStore after every change.
- `GameScreen.kt`: the board (initial screen). Lays out 2 to 4 panels, rotates each to face its seat, handles tap (±1) and hold (±10, repeating) gestures with haptics, and shows the recent change.
- `SettingsScreen.kt`: Players, Starting value, Facing, and RESTART. Also `ChoiceScreen`. Starting over asks first when a game is in progress (`Game.inProgress`).
- `Common.kt`: shared scaffold, back top bar, `NumberEditorScreen` and `ConfirmScreen`.

## Things to know

- **Never rename the DataStore keys** `starting_life` and `lives`. They predate the rename to "score"/"starting value"; changing them drops everyone's saved game.
- Changing players or starting value starts a new game. Facing is display-only and never resets the game.
- The recent change ("+3") sits toward each player's own edge because the center of the board is under the menu button.
- Follow `TOOL_GUIDELINES.md` (Light's Tool Library rules) and LightOS design: monochrome, stock Light components where they exist.
- `README.md` is user-facing. Update it when behavior it describes changes, including `screenshots/` (taken on a real LP3 with `adb exec-out screencap -p`, resized to 540 wide).
