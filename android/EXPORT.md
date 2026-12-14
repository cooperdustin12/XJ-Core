# XJ Drive 0.10.2 diagnostics

After stopping a recording, tap Export diagnostics in Live, Trails or Menu. Android 10 and newer save to Downloads/XJ Drive. On Android 8 and 9 select a destination using the document picker. The quick button always uses the most recently modified recording pair and refuses to export during an active recording. For a particular older session, choose it in Diagnostics history and use Export complete session ZIP.

The archive contains private location information. It never automatically uploads. Share only with intended recipients. Downloads may persist after uninstall.

- motion.csv is the original sensor and timing log including optional events described in TERRAIN.md.
- gps-raw.csv is the original GPS log, including any per-fix gyro statistics.
- track.gpx uses valid recorded fixes.
- hardware.txt lists reported device sensors and audio decoders when exported.
- system.txt captures current battery, thermal status, storage and power saver when available.
- summary.txt identifies the ride, timestamps, distance and timing, event counts and missing streams.

Unavailable data files are omitted. The export cannot recreate streams absent from earlier builds. Live-only views such as the vibration spectrum are not recorded. Other trips, map downloads, personal notes and music stay out of the ZIP.

Regression check: compile checks/BundleCheck.kt with Track.kt, Motion.kt and BundleData.kt on Kotlin/JVM. Pass paths to optional private motion CSV files at runtime only. On Android verify the latest ride after selecting an older ride, the downloaded filename, picker cancellation, offline saving, and behavior with insufficient storage.
