# UltraUntis

An independent Android client for the Untis timetable system, crafted with an optical AGSL Ultra Glass interface, fluid spring physics, Swiss-grid timetable typography, and smart student scheduling tools.

Maintained by **danloGIT / Kardani** ([github.com/danloGIT/UltraUntis](https://github.com/danloGIT/UltraUntis)).

---

## Features

- **Ultra Glass Engine (AGSL)**: Custom borderless frosted glass shaders with tunable blur intensity (default `14 dp`), light/dark-mode optical rim lighting, elastic pull/refraction response without edge clipping artifacts, and pure OLED black support.
- **Swiss-Grid Weekly Timetable**: High-legibility timetable layout with school-provided subject colors enabled by default, smooth contrast-checked text transitions, and clean diagonal/outline styling.
- **Configurable Lesson Indicators**: Customizable outlines, thickness, colors, cross-out styling, and soft glow for exams, substitutions/irregular lessons, and cancellations.
- **Swipeable Overlapping Lesson Details**: Swipe horizontally between concurrent lessons in the detail bottom sheet with synced subject chips, pager indicators, rooms, teachers, classes, lesson info, and exam details.
- **Personal Homework & Reminders**: Add, complete, and delete your own personal homework assignments directly from lesson details or Info Center (`Events`), automatically synced with timetable watermarks and local reminder notifications.
- **Comprehensive Notifications (Opt-In)**: Optional alerts for upcoming homework, exams, cancelled lessons, irregular/substituted lessons, breaks, and next scheduled wake-up alarms — all disabled by default until you opt in.
- **Automatic Wake-Up Alarms**: Calculates your wake-up time from your first scheduled school lesson (with optional skipping of cancelled periods and system Clock sync).
- **WebUntis Profile Picture & Animated Onboarding**: Displays your WebUntis profile photo in the timetable avatar when available and welcomes new users with an interactive setup walkthrough.
- **App Identity & Launcher Disguise**: Optionally switch launcher icon, theme color, and branding between UltraUntis and three official Untis visual styles.
- **Fluid Motion & Tactile Feedback**: Bounded stretching white-dot switches, spring dock/navigation transitions, animated card expansions, and nuanced haptics across interactions.
- **Localization**: Available in English, German, Ukrainian, French, Spanish, Dutch, Polish, Turkish, and more (`AppLocaleManager`).
- **GMS & FOSS Flavors**: Build either Google Play Services or fully free/open-source builds.

---

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, custom AGSL runtime shaders, Miuix foundation components
- **Architecture & DI**: Multi-module Clean/Feature architecture (`app`, `core:*`, `feature:*`), Hilt, Coroutines & Flow
- **Storage & Networking**: Proto DataStore, Room database, Ktor client, Coil 3
- **Application ID**: `org.kardani.ultrauntis` (`versionName` `1.0.0`)

---

## Building & Testing

### Requirements
- Android SDK (compileSdk / targetSdk configured in build-logic)
- JDK 17 or newer

### Commands

Run unit tests:
```bash
./gradlew :feature:timetable:testDebugUnitTest
```

Build GMS & FOSS release APKs:
```bash
./gradlew :app:assembleRelease
```

---

## Privacy

Automatic crash/error telemetry (Sentry) has been removed. All personal homework items, alarms, and preferences are stored locally on your device.

---

## Thanks

- **[BetterUntis](https://github.com/SapuSeven/BetterUntis)** by SapuSeven and its contributors — UltraUntis is built upon BetterUntis's open-source Untis client architecture and API foundation.
- **[Miuix](https://github.com/compose-miuix-ui/miuix)** and the open-source Android/Compose community.

---

## License

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](LICENSE) file for the full license text.
