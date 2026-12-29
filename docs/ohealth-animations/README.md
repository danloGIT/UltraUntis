# OHealth / ColorOS Reverse-Engineered Card Transition Physics

This directory contains the standalone reference constants, fitted spring curves, and Jetpack Compose helper functions reverse-engineered from 165 Hz VFR screen recordings of OHealth / ColorOS card-to-screen morph transitions.

> **Note:** Raw reference videos, extracted frame dumps, and Python tracking scripts live in `OHealthReferenceVideos/` (which is listed in `.gitignore`). This folder tracks only the compact, reproducible mathematical summary and Kotlin reference code.

## Capture & Fitting Pipeline

1. **Frame Extraction:** Frames were extracted from variable-frame-rate recordings (`video_1.mp4` half-width card, `video_2.mp4` full-width card, and `video_3.mp4` predictive-back sway & curved-arc release) using `ffmpeg` passthrough (`-vsync 0` / `-fps_mode passthrough`) so every original compositor frame was preserved.
2. **Exact Timestamps:** Per-frame presentation timestamps (`pkt_pts_time`) were captured via `ffprobe` (up to ~165 Hz VFR).
3. **Container Tracking:** OpenCV + NumPy tracked each morphing card's bounding box (`x, y, w, h`), normalized progress (`0 → 1`), mid-flight corner radius, and background dim/blur curve separately for **open** and **close** transitions.
4. **Damped Spring Fitting:** `scipy.optimize.curve_fit` fitted an analytical damped harmonic oscillator (`dampingRatio`, `stiffness`) independently for open and close transitions across both card widths.

## Pooled Fitted Parameters

| Transition | `dampingRatio` (ζ) | `stiffness` (k) | R² | RMSE | Overshoot | Settle (90%) | Settle (98%) | Settle (99%) |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| `v1_half_open` | `1.071` | `476.9` | `0.9980` | `0.0142` | `0.00%` | `194 ms` | `302 ms` | `348 ms` |
| `v1_half_close` | `0.778` | `183.5` | `0.9963` | `0.0205` | `2.04%` | `213 ms` | `384 ms` | `480 ms` |
| `v2_full_open` | `0.994` | `411.5` | `0.9977` | `0.0152` | `0.00%` | `190 ms` | `284 ms` | `322 ms` |
| `v2_full_close` | `0.761` | `172.2` | `0.9987` | `0.0121` | `2.52%` | `215 ms` | `428 ms` | `501 ms` |
| **`all_open` (used)** | **`1.032`** | **`443.3`** | **`0.9977`** | **`0.0154`** | **`0.00%`** | **`192 ms`** | **`294 ms`** | **`337 ms`** |
| **`all_close` (used)** | **`0.770`** | **`177.7`** | **`0.9973`** | **`0.0174`** | **`2.27%`** | **`215 ms`** | **`411 ms`** | **`491 ms`** |

See [`ohealth_spring_fits.json`](./ohealth_spring_fits.json) for the exact floating-point pooled fits and per-axis (`x`, `y`, `w`) breakdowns.

## Predictive-Back Sway & Curved-Arc Release (`video_3.mp4`)

Four full predictive-back gestures (`g2`–`g5`, `1272 × 2772` @ ~165 Hz VFR, `g1` excluded as RecorderX) were tracked across both the dark card and the home-screen icon handoff. The signature ColorOS sweeping curved arc arises from **two decoupled damped springs** running in parallel — with **strictly upright orientation (`0.0°`–`0.21°`, zero tilt)**:

| Component | `dampingRatio` (ζ) | `stiffness` (k) | R² | RMSE | Overshoot | Settle (90%) | Settle (98%) | Notes |
| :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | :--- |
| **`x_sway` (release)** | **`0.8362`** | **`250.51`** | **`0.9992`** | `0.0047 W` | `0.83%` | `197 ms` | `256 ms` | Mean outward `v₀ = 0.948 W/s` (`g2..g4`) |
| **`scale` (release)** | **`1.0000`** | **`885.96`** | **`0.9921`** | `0.0186` | `0.00%` | `130 ms` | `195 ms` | Faster critically-damped shrink creates the arc |

### Scrub Envelope (`video_3.mp4`)
- **Max horizontal shift:** `0.2075 × containerWidth` (~`20.8%` of screen width)
- **Minimum scrub scale:** `0.755` (`g3` held at `0.7547` before release)
- **Corner radius:** median `92 px` (`0.072 W`), max `126 px` (`0.0991 W`)
- **Card rotation:** `0.0°`–`0.21°` (strictly upright — **no** 2D or 3D tilt)

## Motion Characteristics

- **Asymmetric Open vs. Close:** Opening is slightly overdamped (`ζ = 1.032`, `k = 443.3`) so cards expand crisply and decisively to their target with `0%` overshoot. Closing is softer and slightly underdamped (`ζ = 0.770`, `k = 177.7`) so cards settle back with a natural **`~2.27%` overshoot and spring-back**.
- **Corner-Radius Morph Arc:** `oHealthMorphCornerRadius` interpolates from `startCorner` (`p = 0`) through a sinusoidal mid-flight swell toward `peakCorner` (`p ≈ 0.5`), landing at `0.dp` at full screen (`p = 1`).
- **Positional Overshoot with Subtle Cushion Squish:** `computeOHealthRectMorphBounds` keeps center interpolation C¹-continuous across `p = 0`. When `p < 0` on close, the card primarily overshoots positionally past its resting slot and applies only a tiny proportional cushion squish (capped at `1.8%` horizontal, `3.2%` vertical) before springing back to rest.

## Files in This Directory

- [`README.md`](./README.md) — Capture methodology, fitted parameter table, and usage notes.
- [`ohealth_spring_fits.json`](./ohealth_spring_fits.json) — Machine-readable pooled spring fits copied from `OHealthReferenceVideos/fit_results.json`.
- [`OHealthMotionReference.kt`](./OHealthMotionReference.kt) — Standalone Kotlin/Compose reference implementation mirroring UltraUntis's production helpers in `core/ui/src/main/java/com/sapuseven/untis/core/ui/common/UltraMotion.kt`.

## Jetpack Compose Usage

```kotlin
// Open a card to full screen or centered preview bounds:
progress.animateTo(
    targetValue = 1f,
    animationSpec = oHealthCardOpenProgressSpring(speedScale),
)

// Close with the natural ~2.27% underdamped overshoot & spring-back:
progress.animateTo(
    targetValue = 0f,
    animationSpec = oHealthCardCloseProgressSpring(speedScale),
)

// Compute live morph bounds (do NOT unmount overlay while progress dips below 0f):
val bounds = computeOHealthRectMorphBounds(
    startLeft = origin.left,
    startTop = origin.top,
    startWidth = origin.width,
    startHeight = origin.height,
    targetLeft = targetLeft,
    targetTop = targetTop,
    targetWidth = targetWidth,
    targetHeight = targetHeight,
    rawProgress = progress.value,
)

// Predictive back scrub (upright 20.8% horizontal shift, scale -> 0.755):
val sway = computeOHealthPredictiveSway(
    backProgress = backEvent.progress,
    swipeEdge = backEvent.swipeEdge,
    touchDeltaY = backEvent.touchY - startY,
    containerWidthPx = containerWidthPx,
)
// On commit, launch swayX outward with the fitted video_3 release velocity:
val releaseVelX = oHealthPredictiveSwayReleaseVelocityPx(
    swipeEdge = lastSwipeEdge,
    containerWidthPx = containerWidthPx,
    backProgress = lastBackProgress,
    speedScale = speedScale,
)
swayX.animateTo(
    targetValue = 0f,
    initialVelocity = releaseVelX,
    animationSpec = oHealthPredictiveSwayReleaseSpring(speedScale),
)
```
