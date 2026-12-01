<div align="center">

<!-- Replace with your app icon once uploaded to docs/icon.png -->
<!-- <img src="docs/icon.png" width="96" alt="UltraUntis icon" /> -->

# UltraUntis

**A fast, open-source Android client for WebUntis — built with custom AGSL Ultra Glass, 120 FPS timetable scrolling, and zero tracking.**

[![Latest Release](https://img.shields.io/github/v/release/danloGIT/UltraUntis?style=for-the-badge&color=f4a7c5&labelColor=18181b)](https://github.com/danloGIT/UltraUntis/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/danloGIT/UltraUntis/total?style=for-the-badge&color=a78bfa&labelColor=18181b)](https://github.com/danloGIT/UltraUntis/releases)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge&color=6ee7b7&labelColor=18181b)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF?style=for-the-badge&labelColor=18181b)](https://kotlinlang.org)

[Download Latest APK](https://github.com/danloGIT/UltraUntis/releases/latest) · [Report a Bug](https://github.com/danloGIT/UltraUntis/issues) · [Roadmap](#roadmap)

</div>

---

## Screenshots

<!-- Take these with Demo/Screenshot Mode enabled and drop them into docs/screenshots/ -->
<p align="center">
  <img src="docs/screenshots/timetable.png" width="23%" alt="Weekly Timetable" />
  <img src="docs/screenshots/details.png" width="23%" alt="Lesson Details Sheet" />
  <img src="docs/screenshots/theme.png" width="23%" alt="Ultra Glass & Outlines Settings" />
  <img src="docs/screenshots/infocenter.png" width="23%" alt="Info Center" />
</p>

---

## Download & Install

Grab the latest APK from the **[Releases page](https://github.com/danloGIT/UltraUntis/releases/latest)**:

| Build | Who is it for? |
| :--- | :--- |
| **`UltraUntis-vX.Y.Z-gms.apk`** | **Most users** — standard Android phones with Google Play Services. |
| **`UltraUntis-vX.Y.Z-foss.apk`** | **De-Googled devices** (GrapheneOS, LineageOS, microG) — 100% free of proprietary Google dependencies. |

> **Built-in Auto-Updater:** Once installed, UltraUntis checks GitHub Releases automatically and lets you update straight from **Settings → About** with one tap. *(Ignore `-debug.apk` files unless you're testing.)*

---

## Why UltraUntis?

Official Untis keeps locking down customization and feels sluggish. UltraUntis is built from the ground up to feel native, fluid, and completely yours:

- **Ultra Glass & Dynamic Blur (AGSL):** Real-time frosted glass shaders with optical rim lighting, elastic pull response, pure OLED black support, and **independent controls** for Ultra Glass frosted blur and Dynamic / Progressive scroll blur.
- **120 FPS Timetable:** Lightweight custom Compose layouts and downscaled backdrop blur passes keep weekly flings and vertical scrolling locked at high refresh rates—even on older mid-range phones.
- **Granular Lesson Indicators:** Customize border thickness, colors, glow, and diagonal cross-outs independently for **exams**, **irregular/substituted lessons**, and **cancellations**—with your school's subject colors preserved by default.
- **Swipeable Lesson Details:** Tap overlapping periods to swipe seamlessly between concurrent classes, rooms, teachers, exam info, and homework.
- **Personal Homework & Smart Reminders:** Track your own homework right inside lessons or the Info Center, synced to timetable badges with local reminder notifications.
- **Automatic Wake-Up Alarms:** Automatically schedules your wake-up alarm based on your first real period (optionally skipping cancelled lessons).
- **App Identity & Launcher Disguise:** Switch the app icon, accent color, and branding between UltraUntis and classic Untis styles whenever you want.
- **Opt-In Everything, Zero Telemetry:** Notifications for exams, cancellations, substitutions, homework, and breaks are off until you enable them. Sentry and crash telemetry are completely stripped—your data stays on your phone.
- **Multilingual:** English, German, Ukrainian, French, Spanish, Dutch, Polish, Turkish, and more.

---

## Roadmap

- **`v1.0.4`** — Automatic lesson alarm fixes and expanded in-app stability testing tools. ***Scheduled:*** Dec. 18
- **`v1.1.0`** — Smooth feathered glow & cross-out thickness controls, local *Hide/Ignore lesson* rules, pinch-to-zoom day counts, lesson renaming dictionary, and on-device cancellation detection from notifications. ***Scheduled:*** Q1 2027
- **`v2.0.0`** — Transit integration (starting with VVS), revamped Settings & Info Center Plus, home screen widgets, legacy Android compatibility builds, and a full Addon Suite (AddStore). ***Scheduled:*** *Pre-Release/Alpha*: Q1 2027, *Stable*: Q2 2027 

---

<details>
<summary><strong>Tech Stack & Building from Source (for Developers)</strong></summary>

### Architecture & Libraries
- **UI & Graphics:** Kotlin, Jetpack Compose, custom AGSL `RuntimeShader` & `RenderEffect` pipelines, [Miuix](https://github.com/compose-miuix-ui/miuix) components
- **Architecture:** Multi-module Clean/Feature architecture (`app`, `core:*`, `feature:*`), Hilt, Coroutines & Flow
- **Data & Networking:** Room, Proto DataStore, Ktor, Coil 3
- **Application ID:** `org.kardani.ultrauntis`

### Build Requirements
- Android SDK (`compileSdk` / `targetSdk` defined in `build-logic`)
- JDK 17+

### Commands
```bash
# Run unit tests across all modules
./gradlew testDebugUnitTest :core:api:test

# Build both GMS and FOSS release APKs
./gradlew :app:assembleRelease
```

</details>

---

## Credits & License

- Built on the open-source Untis client architecture and API foundation of **[BetterUntis](https://github.com/SapuSeven/BetterUntis)** by SapuSeven and contributors.
- Powered by **[Miuix](https://github.com/compose-miuix-ui/miuix)** and the open-source Jetpack Compose community.
- Maintained by **Danylo Karpyak ([danloGIT](https://github.com/danloGIT))**.

Licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see [LICENSE](LICENSE) for details.
