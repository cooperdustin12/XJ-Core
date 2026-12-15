# XJ Trails WV 0.5.2

The installed app includes its offline database. Select Trails → All WV, then Find place or Live GPS. Drag and zoom with + and −. Results search named settlements, mapped landmarks and selected amenity categories, not addresses. Searching centers an orange ring, without calculating a route. Recenter returns to GPS. An imported XJMAP can be removed independently of the bundled state map. The package dev.xjcore.trail.wv has its own local data. Back up tracks with GPX before uninstalling older apps. Import GPX only for personal routes.

Gold roads, dashed tan paths, purple railways, dark buildings, green woodland and blue water use different minimum zoom levels. Data is incomplete. A mapped track can be private, closed or impassable. No live closures, terrain model, contour lines, satellite imagery or road routing. Use independent navigation. POI locations on buildings may mark a perimeter vertex.

## Rebuild on Linux

Run from android with Python 3 and osmium installed. The source is the Geofabrik West Virginia OpenStreetMap extract. Use an archived copy to reproduce the same snapshot. The latest download changes over time.

```sh
python3 -m venv /tmp/xjmap-python
/tmp/xjmap-python/bin/python -m pip install osmium
curl -fL https://download.geofabrik.de/north-america/us/west-virginia-latest.osm.pbf -o /tmp/wv.osm.pbf
/tmp/xjmap-python/bin/python tools/state.py /tmp/wv.osm.pbf app/src/main/assets/wv
./gradlew assembleDebug
```

The builder has no dependency on users' trips. Generated tiles are ignored by Git and stored as gzip-compressed XJM1 files in the APK. Extract the database from the APK using unzip with the pattern assets/wv/*. The coordinates are signed millionths of a degree. 0.1° detail cells and 0.5° regional cells use floor for both coordinates, including negative longitude. State overview is simplified. Features that cross cell boundaries are duplicated and deduplicated during rendering. Each entry contains a kind byte, unsigned 16-bit UTF-8 label length, signed 32-bit point count, label, and pairs of signed 32-bit latitude and longitude. Binary numbers use big-endian order. The header has XJM1 plus south, west, north, east. Byte 255 terminates entries. Place search uses tab-separated name, latitude and longitude. Check the build with checks/StateCheck.kt, Routes.kt and Atlas.kt.

## Data license

Map database © OpenStreetMap contributors, derived database under Open Database License 1.0. The full derivative database can be extracted from the app. Preserve attribution and license when redistributing. The app source and personal trip logs are separate from that database.

https://www.openstreetmap.org/copyright
https://opendatacommons.org/licenses/odbl/1-0/
https://download.geofabrik.de/north-america/us/west-virginia.html

## 0.10.7 water names and NPS layers

Use the Geofabrik West Virginia extract and the NPS Land Resources Division boundary layer. Generate the base directory with places.py at a separate path before running the following from android. The new directory and geometry are local build assets. Water geometry and the search index derived from OpenStreetMap are distributed under ODbL 1.0. Regenerate after changing the source extract and bump the Directory cache filename on data changes.

```sh
curl -fGsSL 'https://services1.arcgis.com/fBc8EJBxQRMcHlei/arcgis/rest/services/NPS_Land_Resources_Division_Boundary_and_Tract_Data_Service/FeatureServer/2/query' --data-urlencode "where=UNIT_CODE IN ('NERI','GARI','BLUE','HAFE')" -d 'outFields=UNIT_CODE,UNIT_NAME&outSR=4326&f=geojson&geometryPrecision=6' -o parks.geojson
python tools/waters.py west-virginia.osm.pbf parks.geojson base.db app/src/main/assets/wv
python checks/waters.py
```

Explore → Layers controls water names and two optional NPS overlays across the WV maps. New River Gorge is green. Gauley River, Bluestone and Harpers Ferry are yellow-green. Geographic points are map references, not fishing access points. Rivers may have several results near different towns. Boundaries are simplified and do not establish public ownership. Check access locally.
