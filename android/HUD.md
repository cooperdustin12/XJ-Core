# Trail HUD 0.4.1

Android test package dev.xjcore.trail.hud. The previous Horizon app and its private data remain separate. The bottom menu switches between the HUD and the original troubleshooting screen in the same activity. Both use TrailService and the same trip. Use Diagnostics for calibration, history and exports. Sensor calibration is unchanged from Horizon.

## Parked setup

Try Demo before starting a trail. Edit or tap a tile to choose local time, adjusted trip distance, elapsed or moving time, GPS accuracy, speed, course, pitch, roll or fix count. Hide individual tiles or either major panel and switch units. Preferences stay in local WebView storage. Demo is synthetic and cannot write trips. No external map requests or internet permission. Leave the dashboard visible for live use.

## Interpretation

The cyan line shows a north-up GPS breadcrumb trace in a local projection. Its square marks the start. The car follows direction of travel and becomes an unoriented XJ marker when course is unavailable. Gaps over 15 s break the path. Display sampling limits drawing cost on long trips. Exports retain original GPS points. Course needs speed at least 1.5 m/s and accuracy radius at most 15 m. Prefer an available GPS bearing with no reported accuracy or accuracy within 35 degrees, otherwise estimate course from separated fixes in the last ten seconds. Fixes expire after six seconds. No magnetic heading, road maps or routing. Tilt is experimental and hidden when tracking is uncertain. Configure while parked.

## Device checks

Start a trail and accept permissions. Verify HUD and Diagnostics show the same speed and fix count. Change tabs during one session and export a single ZIP after stopping. Rotate the display and verify tile persistence. Test a stop, stale GPS, signal recovery and screen lock. Android device testing is pending.
