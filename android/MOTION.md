# XJ Motion Lab 0.3.3

Separate Android package dev.xjcore.trail.motion. Keep Trail Lab installed for its history. Start outdoors or indoors with location enabled and recording permissions granted. Motion recording starts without waiting for a GPS fix. GPS loss does not end recording. Turning location off explicitly ends the session. Open Saved trails after a restart.

## Bench check

Place the phone on a stable surface. Start a trail and confirm both counts advance. Measure stationary gyro baseline for five seconds. Repeat while rotating to check rejection. Rock each axis separately, then lock the screen for 30 seconds. Unlock, stop and export motion CSV. Check each stream separately for timestamp gaps. A locked screen may affect delivery. Live rates are session averages. Preview goes stale after 1.5 seconds without a sample.

## CSV

Rows carry version, event, monotonic elapsed_ns since boot, x, y, z and optional utc_ms. Use elapsed_ns for alignment. Events gyro_rad_s and accel_m_s2 contain uncorrected Android sensor outputs in phone axes, including gravity for acceleration. bias_rad_s records the baseline estimate only. No mounting calibration or angle estimation. Start and fix events carry UTC time for matching GPX. CSV omits positions but retains timestamps. Keep all field exports private. GPX retains the existing window summaries. A session without fixes can still export CSV.

Data is buffered until 40 rows, baseline completion or normal stop. A crash may lose buffered rows. Android hardware tests remain required.
