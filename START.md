# XJ-Core 0.5.0 • Offline drive review
**Engineering prototype | 1997 XJ 4.0 automatic | December 13, 2026**

Open DriveReview.html in a modern browser. It contains a fictional RPM drop at 12:01 UTC. Switch between engine RPM, throttle and fuel trim. Move the slider, export the 20-second window and reopen the result. No account, internet, location permission or server is needed. The app reads one file at a time and holds it in memory. Reload to clear it. Saved CSV files remain on disk.

## First real data
1. Keep 0.4 intact. Extract the new folder and run bash scripts/check.sh, bash scripts/gps-test.sh and bash scripts/setup.sh there. Use an installed Linux environment with g++, venv and pip. Setup downloads pyserial. No hardware needed.
2. Activate ESP-IDF 5.4.x and run bash scripts/build.sh. This builds only. Save the first compiler error and version if it fails. See README.md for proposed pinout and bench steps. Do not flash until the board configuration is confirmed.
3. With the Jeep parked and the correct USB adapter identified, follow README.md to collect 30 seconds from DragonOS. Use samples.csv in Open CSV. Check the signal list and longest gap. Key on with engine off may produce zero RPM. If no samples arrive, keep session.jsonl for troubleshooting.
4. Separately import a copy of XJ0000.CSV from the GPS card. The dashboard accepts unquoted UTC CSV in the supplied schemas up to 16 MiB, with continuous timestamp ordering. GPS records have no simulation field. GPS exports include coordinates and times. Use synthetic engine data for demos.

## Verification record
Passed in Linux here: 4 Python parser tests, 7 scripted serial cases, C++ GPS logging and error checks. Headless Chromium at 390 px tested example, sensor selection, clip export and reload, simulated recorder CSV, single GPS fix and invalid coordinate rejection. To repeat the optional browser checks run python tests/browser.py after setup in an environment with Playwright and Chromium. Set CHROME to the browser binary if needed.

Pending: board build, physical tests, OBD/ESP integration, power management and a single clock for the two logs. No fault diagnosis, live dashboard, wireless sync or unattended vehicle operation in this release. Bench use only.
