# Untris

A fast, open-source Android client for WebUntis.

## About

Untris is an Android client for WebUntis, focused on a smooth timetable experience and customization.

## Tech Stack

- Kotlin, Jetpack Compose
- Hilt, Coroutines & Flow
- Room, Proto DataStore, Ktor, Coil 3

## Building from Source

### Requirements

- Android SDK
- JDK 17+

### Commands

```bash
# Run unit tests across all modules
./gradlew testDebugUnitTest :core:api:test

# Build release APKs
./gradlew :app:assembleRelease
```

## Credits

- Built on the open-source Untis client architecture and API foundation of BetterUntis by SapuSeven and contributors.
- Powered by Miuix and the open-source Jetpack Compose community.

## Maintainer

Maintained by Zubair.

## License

Licensed under the GNU General Public License v3.0 (GPL-3.0). See LICENSE for details.
