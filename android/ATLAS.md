# XJ Trails 0.5.1 • offline vector basemap

Open Trails and tap Load map. Select an extracted .xjmap file. One validated pack lives in app-private storage. Tap the attribution line to remove it. Existing tracks and routes remain independent. Choose Live GPS to explore, or select a route and Follow. The blue dot requires a GPS fix within 15 m reported accuracy and six seconds of age. Drag to pan and use + or − to zoom. Recenter cancels the offset. Use Overview for the selected route or full pack if no route is selected.

Map colors include gold main roads, gray local roads, dashed tan tracks and paths, blue water and green woods. Paths include footways. A line gives no assurance of vehicle access, surface, connectivity or safety. The map contains no elevation contours, road routing or hazard updates. The app continues existing recorded-route guidance. North remains up. Obtain current local access information and carry independent navigation.

## Rebuild

Use tools/build_atlas.py with a regional Geofabrik .osm.pbf and private GPX tracks. Requires Python with osmium installed. Map bounds are buffered and rounded outward. A pack is a regional subset and exposes approximate area even without the tracks. Keep local packs and GPX files outside Git. Rendered features use OSM ways and selected place nodes. Complex relations, polygons crossing the boundary and minor features may be omitted. The app reads up to 150,000 features, 3 million vertices and packs smaller than 32 MB.

Map data © OpenStreetMap contributors, available under ODbL 1.0.
https://www.openstreetmap.org/copyright
https://opendatacommons.org/licenses/odbl/1-0/
West Virginia source https://download.geofabrik.de/north-america/us/west-virginia.html
