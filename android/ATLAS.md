# Atlas stabilization · 0.13.1 (53)

Apply the 0.13.0 instructions below with one extra step. After creating the Atlas files and before running Gradle, run `python3 tools/lane_index.py` from android. This writes the local-only wv/lanes.tsv asset. The APK check reconstructs all 821 rows from the pinned Atlas tiles and compares the exact bytes. No new map download is needed.

- Drive reads all lane candidates independently of viewport and zoom. Pending, missing or ambiguous data suppresses the maneuver hint, even if two nearby approaches share a label. The arrows remain advisory. GPS and route conditions below still apply.
- Search mapped addresses in order with a complete house number, street, optional city and ZIP. Only the final alphabetic token supports partial matching from three letters. Include any directional suffix before the city. Unit-level positioning is unavailable. Distinct coordinates can indicate duplicate source records or separate mapped points. Confirm the entrance. Business listings still use the inherited directory.
- Satellite imagery decodes on the worker only when selected. A separate 4 MiB bitmap cache per map supplements active viewport references. This is not a total heap limit. Turning the layer off releases the cached photos after the worker updates. The HUD reads geometry without decoding imagery. Check the map status for imagery date and partial or absent coverage.
- Device validation remains open. Exercise stale GPS, recovery, rapid pan and layer toggles, boundary turns and repeated HUD rotation. Compare frame times, heap, GC, temperature and screen-off battery to build 52. Confirm geographic data independently before release.

---

# XJ Drive Local 0.13.0 (52) · Atlas

Start with the [0.12.1 street bundle](STREETS.md). Keep Local and Preview separate. The additions work offline after packaging. The existing optional network services retain their own behavior.

## Field controls

- Search for a mapped number and street, optionally a city or ZIP. Try 123 Capitol St Charleston. Pick the result to use the existing pin or destination flow. House numbers must match exactly. Street words support prefixes and common suffixes. Address points may be inside a building. Confirm road access separately.
- Tap Block in Explore. Layers includes 3D buildings, tracks, turn lanes and satellite. Satellite starts off. Zoom in around Charleston to load the imagery. The 99 tiles cover 37.9–38.8° N and 82.1–81.0° W at roughly 17–22 m per output pixel. Imagery is dated October 22, 2026. It cannot resolve individual lanes.
- Terrain shows 50 ft contours at close zoom using the existing elevation samples. Closer contour spacing does not improve source resolution. Gold dashed tracks may show a name, surface and grade classification. Tracks are visual references. Neither inclusion nor missing restrictions establish access or passability.
- Lane panels show the inbound compass direction and mapped turn options from left to right. A dot indicates unspecified direction. Drive can repeat these near a maneuver when an endpoint is within 8 m and its inbound compass sector agrees within 24 degrees. Conflicting matches are suppressed. The readout requires a live fix with reported accuracy within 15 m, route offset below 15 m and a maneuver 5–150 m ahead. No lane positioning, lane selection or changes to routing costs. Follow signs.
- Open Dashboard and select 3D terrain. The terrain mesh places up to 350 nearby building footprints at sampled elevations. Drag to rotate. During active recording a valid recent phone fix can refresh the sampled center after 180 m and at least 10 seconds. Last GPS sample is a snapshot. Stale fixes do not move it. Jeep and ESP32 remain offline.

## Geometry and provenance

The street map uses oblique walls and roofs with compressed vertical scale and ground elevation tint. Exact ring matching avoids carrying metadata between changed footprints. The HUD uses a rotated terrain projection and depth buckets. Roofs are illustrative. Of 464,511 input buildings, 120 have a usable metric height, 4,978 use 3 m per mapped level and 459,413 use a symbolic 5 m. Unmatched street footprints also use 5 m. No clearance, slope safety or survey inference.

Map data © OpenStreetMap contributors, [ODbL 1.0](https://www.openstreetmap.org/copyright). The derived database is under assets/wv/atlas in the APK. Use the December 17 Geofabrik WV extract from STREETS.md. Base geometry is December 13. Counts include extract margins. There are 41,785 address records, 15,295 track or forest road ways and 821 directional lane records. Track tagging varies. Conditional or recognized restricted ways are filtered from these added road layers. Only supported explicit multi-lane turn tags are shown.

Contains modified Copernicus Sentinel data 2026. [Copernicus Sentinel legal notice](https://sentinels.copernicus.eu/documents/247904/690755/Sentinel_Data_Legal_Notice). [Sentinel-2 L2A true color source](https://sentinel-cogs.s3.us-west-2.amazonaws.com/sentinel-s2-l2a-cogs/17/S/MC/2026/10/S2C_17SMC_20261022_0_L2A/TCI.tif) via AWS. SHA-256 85d55a16fd5e46562aaafb61108e45c8e5029ddfc234110b7e0b84113caeb272. Reprojected, cropped, averaged and JPEG encoded.

## Rebuild and check

From android with the street bundle restored, use an empty atlas directory. Requires osmium, NumPy, Shapely and GDAL. Leave large data out of Git. A changed input or encoder can change the pinned snapshot. Independently verify any regenerated data before updating its digest.

```sh
A=app/src/main/assets
python tools/atlas.py /path/to/wv.pbf "$A/relief.bin" "$A/wv/atlas"
bash tools/satellite.sh /path/to/TCI.tif "$A/wv/atlas"
./gradlew :app:assembleDebug :app:testDebugUnitTest
python checks/package_assets.py app/build/outputs/apk/debug/app-debug.apk
python checks/street_assets.py app/build/outputs/apk/debug/app-debug.apk /path/to/trusted-preview-49.apk
python checks/hud_controls.py
python checks/atlas_hud.py
```

Use the local test fixture properties in the Ridgeline guide. AtlasPlusTest produces city, satellite and lane PNGs and a HUD geometry fixture under app/build. Verify coverage edges, low-memory behavior, rotation, GPS loss, track restrictions, address ambiguity and signage on a physical phone before release.

---

Historical release notes follow.

# XJ Trails 0.5.1 • offline vector basemap

Open Trails and tap Load map. Select an extracted .xjmap file. One validated pack lives in app-private storage. Tap the attribution line to remove it. Existing tracks and routes remain independent. Choose Live GPS to explore, or select a route and Follow. The blue dot requires a GPS fix within 15 m reported accuracy and six seconds of age. Drag to pan and use + or − to zoom. Recenter cancels the offset. Use Overview for the selected route or full pack if no route is selected.

Map colors include gold main roads, gray local roads, dashed tan tracks and paths, blue water and green woods. Paths include footways. A line gives no assurance of vehicle access, surface, connectivity or safety. The map contains no elevation contours, road routing or hazard updates. The app continues existing recorded-route guidance. North remains up. Obtain current local access information and carry independent navigation.

## Rebuild

Use tools/build_atlas.py with a regional Geofabrik .osm.pbf and private GPX tracks. Requires Python with osmium installed. Map bounds are buffered and rounded outward. A pack is a regional subset and exposes approximate area even without the tracks. Keep local packs and GPX files outside Git. Rendered features use OSM ways and selected place nodes. Complex relations, polygons crossing the boundary and minor features may be omitted. The app reads up to 150,000 features, 3 million vertices and packs smaller than 32 MB.

Map data © OpenStreetMap contributors, available under ODbL 1.0.
https://www.openstreetmap.org/copyright
https://opendatacommons.org/licenses/odbl/1-0/
West Virginia source https://download.geofabrik.de/north-america/us/west-virginia.html
