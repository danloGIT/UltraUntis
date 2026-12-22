<div align="center">

<!-- if you were wondering why it said to put my icon here, it's because this WAS written by AI. sry, didn't know markdown, but finally self-made -->

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="htext.png" />
  <source media="(prefers-color-scheme: light)" srcset="htext-light.png" />
  <img alt="UltraUntis" src="htext.png" width="420" />
</picture>

<br />

**A fast, open-source Android client for WebUntis without the bloat or tracking.**

[![Latest Release](https://img.shields.io/github/v/release/danloGIT/UltraUntis?style=for-the-badge&color=f4a7c5&labelColor=18181b)](https://github.com/danloGIT/UltraUntis/releases/latest)
[![Latest Pre-Release](https://img.shields.io/github/v/release/danloGIT/UltraUntis?include_prereleases&label=pre-release&style=for-the-badge&color=f4a7c5&labelColor=18181b)](https://github.com/danloGIT/UltraUntis/releases?q=prerelease%3Atrue)
[![Downloads](https://img.shields.io/github/downloads/danloGIT/UltraUntis/total?style=for-the-badge&color=a78bfa&labelColor=18181b)](https://github.com/danloGIT/UltraUntis/releases)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-6ee7b7?style=for-the-badge&labelColor=18181b)](LICENSE)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose-7F52FF?style=for-the-badge&labelColor=18181b)](https://kotlinlang.org)

[Download Latest APK](https://github.com/danloGIT/UltraUntis/releases/latest) · [Download Latest Pre-Release](https://github.com/danloGIT/UltraUntis/releases?q=prerelease%3Atrue) · [Report a Bug](https://github.com/danloGIT/UltraUntis/issues) · [Roadmap](#roadmap)

</div>

---

## Download & Install

Get the latest stable APK from the **[Releases page](https://github.com/danloGIT/UltraUntis/releases/latest)**, or try the newest beta/alpha from the **[Pre-Releases page](https://github.com/danloGIT/UltraUntis/releases?q=prerelease%3Atrue)**:

| Build | Which one should I pick? |
| :--- | :--- |
| **`UltraUntis-vX.Y.Z-gms.apk`** | **Most users** — regular Android phones with Google Play Services. |
| **`UltraUntis-vX.Y.Z-foss.apk`** | **De-Googled devices** (GrapheneOS, LineageOS, microG) — no Google dependencies. |

> **Auto-updates:** UltraUntis checks GitHub Releases automatically, so you can update directly from **Settings → About**. *(Skip `-debug.apk` unless you're testing.)*

---

## Why UltraUntis?

The official Untis app is slow, clunky, barebones on animations, barely customizable, and ships with tracking. UltraUntis fixes that.

---

## Roadmap

- **`v1.0.8`** *(Dec. 29)*: Minor bugfix update & Animation bugfix (***Update!: I'll be adding finer control over the UI & it's appearance, suggested by a friend***).
- **`v1.1.0`** *(Q1 2027)*: Glow and cross-out thickness settings, local rules to hide/ignore lessons, pinch-to-zoom day counts, custom lesson renaming, and local cancellation detection via notifications.
- **`v2.0.0`** *(Alpha: Q1 2027 · Stable: Q2 2027)*: Public transit integration (starting with VVS), reworked Settings & Info Center Plus, home screen widgets, older Android support, and an addon system (AddStore).

---

<details>
<summary><strong>Tech Stack & Building from Source</strong></summary>

### Stack
- **UI:** Kotlin, Jetpack Compose, AGSL shaders, [Miuix](https://github.com/compose-miuix-ui/miuix) *(migrating to COUI soon)*
- **Structure:** Multi-module (`app`, `core:*`, `feature:*`), Hilt, Coroutines & Flow
- **Data & Network:** Room, Proto DataStore, Ktor, Coil 3
- **Application ID:** `org.kardani.ultrauntis`

### Requirements
- Android SDK (`compileSdk` / `targetSdk` set in `build-logic`)
- JDK 17+

### Build Commands
```bash
# Run unit tests
./gradlew testDebugUnitTest :core:api:test

# Build GMS and FOSS release APKs
./gradlew :app:assembleRelease
