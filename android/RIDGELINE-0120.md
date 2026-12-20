# XJ Drive Local 0.12.0 (50)

This branch builds the Android development app. See the [shared handoff on main](https://github.com/cooperdustin12/XJ-Core/blob/main/HANDOFF.md) before continuing. The original Preview stays separate. This debug build uses the Local application ID and updates an earlier Local install only if the debug signing certificate matches. Do not uninstall an existing copy to resolve a signing conflict.

## Try it while parked

1. Pan the map and open Dashboard, or select a point and open Dashboard. A selected pin takes priority over a panned map. Compare the origin label with the location you intended. Direct launches without a map reference show a labeled Spruce Knob sample.
2. Drag the terrain left or right, rotate by 45° or tap N to face north. The compass indicates view direction. The pin is the map reference, independent of phone heading. Switch to Trace for the north-up trail. Recording starts in Trace. Demo readings are synthetic and disabled during recording. Diagnostics, recording and export remain native.
3. Try Nearby with a fresh GPS fix, then Search this area and Use my GPS. Results show approximate straight-line distance and direction. No bearing is given inside the stated accuracy radius. A pin can refer to a building or approximate feature location. Distance does not imply a road, legal access or an open business.

The 3D panel uses USGS elevation via Mapzen and AWS Terrain Tiles, described in [TERRAIN.md](TERRAIN.md). It reads 81 rows on a background thread, decodes signed eastward deltas and selects an approximately square 81 × 81 patch at roughly 93 m intervals. The screen shows approximately 4.8 km across the middle of this 7.4 km patch. Relief shading and exaggerated heights aid interpretation. Contours are approximate 50 m intervals. No imagery download, road guidance, live vehicle positioning or surveyed slopes are implied. Incomplete patches are unavailable. The phone supplies live readings. No ESP32 or Jeep transport has been added.

## Rebuild from this branch

Use JDK 17, SDK Platform 35, Build Tools 35.0.0 and the Gradle wrapper. Open the android folder in Studio. Use the default debug variant for Local. The historical sideBySide property selects the Preview ID and should be left unset. Avoid the old build 49 init script.

Git excludes bulk assets. From a trusted copy of the 0.11.10 Preview APK matching [the baseline digest](https://github.com/cooperdustin12/XJ-Core/blob/main/PROJECT_STATUS.md), stage the assets separately. Copy only missing ignored datasets into app/src/main/assets. Preserve the tracked HUD and other tracked files. Keep personal data, APKs and signing keys out of Git.

Run from android with SDK build tools on PATH.

```sh
./gradlew --max-workers=1 -Pkotlin.compiler.execution.strategy=in-process :app:assembleDebug
apk=app/build/outputs/apk/debug/app-debug.apk
apksigner verify --print-certs "$apk"
zipalign -c 4 "$apk"
python3 checks/package_assets.py "$apk"
python3 checks/menu.py "$apk"
python3 checks/dashboard.py "$apk"
python3 checks/nearby.py
python3 checks/ridgeline.py
python3 checks/hud_controls.py
./gradlew --max-workers=1 :app:testDebugUnitTest
```

Browser checks require Python Playwright and Chromium. The app now preserves gzip filenames during asset merge. Host tests use UTF-8 byte APIs supported by the Android compilation classpath. For the two optional fixture tests supply -Dwv.samples=/absolute/path/to/samples/ and -Dtrip.fixture=/absolute/path/to/trip.json to Gradle. The trailing slash matters. Use the public agency responses described in [FIELD.md](FIELD.md) and public city route from [REGIONAL.md](REGIONAL.md). Check XML for skips. Robolectric and headless browser tests do not validate physical sensors, actual WebView performance or background recording on the target device.

## Before hardware

Keep hardware disconnected during software validation. Confirm the actual board markings and board revision against manufacturer documentation before any bench plan. Separately review firmware logging, storage shutdown and failure handling. Require explicit source, units, timestamps, freshness, missing-data behavior and read-only boundaries before displaying vehicle values. Never substitute demo or phone values for ECU measurements.
