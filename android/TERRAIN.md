# 0.10.0 preview

Run python3 tools/terrain.py from android before building, in addition to the prior WV assets. Requires Python, numpy, scipy, Pillow and curl. Uses 240 public AWS Terrain Tiles (Mapzen Terrarium, zoom 10, USGS terrain in WV). See https://github.com/tilezen/joerd/blob/master/docs/attribution.md and https://registry.opendata.aws/terrain-tiles/. No onX data is used. Generated assets stay outside Git.

Explore → Terrain enables shaded relief and approximate crosshair feet within 36.9–40.8 N and 82.8–77.5 W. Trails → select a saved route → Elevation profile samples the grid at intervals of 100 m or longer. Spacing is about 200 m, so never infer clearance, short grades, access rights or trail safety. The graphic is terrain along the saved line. Zooming in cannot add detail. Only the main map has the optional layer. Test on airplane mode, near coverage edges, with segmented routes and on rotation.

The Explore map caches the last projected route by viewport, dimensions and route identity. It skips subpixel vertices during drawing, keeping break points and endpoints. Record device frame timings during identical long-route pans and zooms on both versions before drawing FPS conclusions.

Menu → Vehicle intelligence runs in the foreground. Test parked only with a secured mount. Choose mount and cylinder count, allow at least 4 quiet seconds with engine off and save its reference. Configuration persists. Recent state changes are in memory. No vehicle connection or ECU data is simulated. The estimated RPM assumes one dominant firing frequency in a four-stroke engine. Harmonics and external vibrations can mislead it. Quiet is not proof of engine shutdown. The display does not identify mechanical faults.

PulseCheck.kt replays motion CSVs using timestamps and tests synthetic rate limits. Run with Pulse.kt on the JVM. The datasets used to tune these checks are private. Results are in-sample. Repeat independently before relying on thresholds. Compare against synchronized OBD readings later. Test unavailable sensors, screen lock and returning to the view. The prior recording schema is preserved. The new spectrum and events are not persisted to track exports.

Comparative backlog from public onX feature descriptions: offline region selection, route editing, 3D terrain, land access data, dated condition reports. Require provenance, update times and offline availability indicators before exposing access or closure information.

## 0.10.1

Terrain → Areas can save one 3-by-3 block of zoom 12 Terrarium tiles around a WV crosshair. This sends tile IDs to AWS only on explicit request. A validated replacement is saved in app-private storage. Show saved returns to its center. Base shading remains unchanged. Detail elevations (~30 m grid spacing) feed the crosshair and profile. At close zoom, contours also use that grid. The 500/200/100 ft line intervals reflect scale, not surveyed accuracy. Expect discontinuities at grid edges.

Trails → Plan route uses straight segments between crosshair positions. Undo, fit, preview profile and name up to 100 points. Confirm access and actual road alignment independently. Exit leaves a resumable in-memory draft. Save before closing. Land ownership and seasonal restrictions are not included.

The motion CSV keeps seven columns. Optional gravity_m_s2, linear_m_s2, magnetic_uT rows use x/y/z in phone axes. pressure_hPa uses x only. fix_quality x/y/z are ellipsoid altitude, vertical accuracy and horizontal accuracy in meters. gnss_counts x/y/z are distinct satellites reported, distinct satellites used, and signal count at callback time. Missing fields mean unavailable. Match by elapsed_ns rather than row order. No ECU data. The ZIP includes location data in track.gpx.

## 0.10.3 statewide grid

Run python3 tools/terrain.py before packaging. Dependencies are Python, NumPy, SciPy, Pillow and curl. The builder caches 30 Skadi HGT tiles in HGT_CACHE (default /tmp/hgt) from https://s3.amazonaws.com/elevation-tiles-prod/skadi/ and samples every third arcsecond in the original WV bounds. Isolated improbable elevations are filtered, including replacement of remaining negative cells with local medians. This is an approximate visualization. Grid spacing varies with latitude and does not indicate vertical accuracy. Horizontal delta encoding uses signed 16-bit big endian meters, resetting every row. The grid and the generated renderer must be updated together.

Terrain starts enabled and remembers the user's preference. The 6,361 by 4,681 grid uses approximately 57 MiB decoded. The hillshade uses a separate downsampled raster. Statewide contours start at zoom 0.045. The optional ~30 m area saved by previous versions remains compatible. Areas displays its center, date and size. Show area fits its rectangle until the next gesture. Delete requires confirmation and removes only the app-private detail file.

JVM tests: compile Grid.kt, Topo.kt, Routes.kt and both checks/GridCheck.kt and checks/TopoCheck.kt. Run dev.xjcore.trail.GridCheckKt and dev.xjcore.trail.TopoCheckKt from android. Verify on phone with airplane mode, previous detail area, terrain toggle and rotation. Compare gesture latency, thermal behavior and memory on a long recorded trail before broad rollout.
