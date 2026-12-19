# Changelog

## v1.3.0 – UNTRISS Ultra Glass Evolution
- Rebranding: ULTRA UNTIS → UNTRISS everywhere (app name, theme, identity, launcher)
- Crash hardening: structural RenderNode cycle guard (`parentCoordinates`) for LayerBackdrop / DrawBackdrop, self-export and re-entrant-recording protection, quantized render parameters to stop per-frame effect invalidation, pager animations guarded against unmeasured layouts
- AGSL progressive blur for top/bottom and left/right edges (API 33+ RuntimeShader, graceful fallback below), clamp-to-edge sampling — no seams or black bars
- Controlled elastic motion (`ultraElasticSpring`, capped glass tilt/pull) across dock, switches, checkboxes, pager indicators and buttons, with specular edge glow
- Interactive Ultra Glass Benchmark in Settings → About → Developer / Stability Suite: draggable refraction droplet, live Gaussian blur 0–18 dp, animated switches/pager/dock, selective diff-blur comparison, in-memory-only fake-user generator
- Hidden one-time PerformanceAutoTuner after onboarding/upgrade: frame timing (avg FPS, p95, jank) picks Ultra/Balanced/Smooth/Lite and stores it in settings.proto
- Info Center messaging: compose and reply via authenticated WebUntis REST with honest server-error handling, real attachment display/download/open/share via FileProvider, opt-in background new-message notifications (WorkManager, FOSS/GMS-safe)
- Homework: mark WebUntis and custom homework done (WebUntis locally, clearly labelled — server state untouched), progress statistics card with 14-day chart
- Timetable: selective diff blur (only changed lessons blur on refresh), local-only hide / mark-as-cancelled in lesson details, localized centered pull-to-refresh label
- Settings: settings search now finds individual settings (e.g. cross-out thickness), not just categories; frameless colour-coded category icons; Restart Welcome Screen; complete German localization for all new strings

## v1.2.0 – Beyond the Timetable
- Home Dashboard 2.0 accessible via the Home tab
- Current and next lesson hero with live countdown
- Today's timetable overview with lesson states
- Schedule changes overview for cancellations and substitutions
- Homework and upcoming exams previews on the dashboard
- Original Ultra Matt Glass bottom dock integrated on the dashboard
- More consistent navigation across all main sections
- Faster builds via Gradle configuration cache and worker tuning
- Shared settings flow for faster app startup

## v1.1.0
- Smooth feathered glow for timetable lesson cards
- Cross-out thickness controls for cancelled lessons
- Project rebranded as UNTRISS
- Maintainer: Zubair

## v1.0.3
- Rebranding and cleanup
- Maintainer updated to Zubair

## v1.0.0
- Initial release
