# Drive • WV offline road preview 0.6.0

Open Drive, Search offline, choose a destination, then use From GPS to select an alternate start for preview. Plan calculates a car route to a nearby road, Overview fits the route, Steps lists distance from the start, and Guide starts again from fresh GPS. The blue dot marks current location, orange is destination, green is a chosen start. Hold the map to pin a start or destination. Save stores a local favorite. Open Saved in search to retrieve it. Unsave deletes only that favorite. GPS and rerouting work with Drive open. End cancels guidance. No network, traffic updates, voice prompts, road legality check, emergency dispatch or background navigation. Review while parked.

Search uses an offline FTS4 database and prefix matches in the name, category, mapped postal address, locality and aliases. Try Walmart Belle, Walmart 25309, camping, pharmacy or a mapped street address. The city is the OSM address field when available. Near indicates a nearby settlement. By indicates a nearby named road, which may be separated by a physical barrier. Direct distances are straight-line estimates. A point can be a building centroid. Neither entrances nor facility availability are verified. The index is incomplete.

## Road algorithm

Directed offline road graph with way geometry simplified between junctions, limited car access filtering, blocked barrier nodes, one-way handling and a subset of via-node turn restrictions. A* searches incoming-edge states using road-class time weights. Snapping uses the nearest road vertex within 250 m, including the possibility of a wrong carriageway or disconnected parking aisle. Turn hints reflect name changes and geometric angles. Same-name forks, exits, roundabouts, complex restrictions, closures, conditional rules and roads beyond the state extract can be missed. The pin may be separated from the route by an inaccessible area. Verify access and signs. Do not rely on this preview for emergencies.

## Rebuild

Follow WEST_VIRGINIA.md for the base tiles, then from android run the following before Gradle. Use only temporary files created by the local extractor. Python pickle intermediates are unsafe from untrusted sources.

```sh
/tmp/xjmap-python/bin/python -m pip install numpy scipy
tmp=$(mktemp -d)
/tmp/xjmap-python/bin/python tools/extract.py /tmp/wv.osm.pbf "$tmp"
/tmp/xjmap-python/bin/python tools/places.py "$tmp" app/src/main/assets/wv/search.db
/tmp/xjmap-python/bin/python tools/graph.py "$tmp" app/src/main/assets/wv/car.gz
./gradlew assembleDebug
```

Database © OpenStreetMap contributors, via Geofabrik, licensed under ODbL 1.0. See WEST_VIRGINIA.md for links. The derived SQLite FTS4 and compressed directed graph files are included under assets/wv inside the APK. No field logs are used to build the databases.

## Nearby search 0.7.1

Use Drive → GPS to grant precise location, then Search. Saved sorts by distance with a fix and alphabetically without one. Category shortcuts use exact directory types and display ten nearest entries by approximate direct distance. Availability, access and drive times are unknown. Search text retains relevance ranking. During category or Saved browsing the picker checks every two seconds for fix loss or acquisition and refreshes at the top after 100 m of movement. Refresh GPS requests a new ranking from the current fix. Drive requires a fix within six seconds and reported accuracy within 25 m.

For indoor checks, press From GPS → Search or saved place, select a town, then Search → From pin → Fuel. Repeat with a different town. This changes the ranking origin without injecting GPS readings. Switch the route start back to My GPS position for live use.

Hold a result to save or unsave it. Recent stores up to 20 distinct selected positions in local preferences, newest first. Clear recent removes that history separately from Saved and recordings. The list stores place records, not the GPS position used for ranking. Run python3 checks/nearby.py to exercise the packaged database with simulated origins.
