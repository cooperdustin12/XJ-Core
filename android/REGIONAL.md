# Regional routes • 0.11.1

Open Menu → Regional routes. These are offline planning previews. The existing WV router still handles arbitrary WV road trips. Outside WV the regional map shows county outlines, selected Census highways and the included route lines. There is no regional address index or automatic cross-border rerouting.

| Neighbor | WV departure and destination pairs, both directions |
|---|---|
| Ohio | Parkersburg – Marietta, Wheeling – St Clairsville, Huntington – Ironton |
| Kentucky | Huntington – Ashland, Williamson – Pikeville, Kenova – Grayson |
| Virginia | Bluefield – Tazewell, White Sulphur Springs – Covington, Wardensville – Winchester |
| Maryland | Keyser – Cumberland, Terra Alta – Oakland, Martinsburg – Hagerstown |
| Pennsylvania | Morgantown – Uniontown, Weirton – Pittsburgh, Wheeling – Washington |

Each direction has its own OSRM geometry and maneuvers. Step selection centers the map. Orange marks the start, green the end. Gray nearby segments have no implied connection. The Pin button uses map center except on Access, where it uses the operator marker. Live GPS is displayed while the detail screen is active with precise permission. Internet links are optional.

## Off-road coverage and limits

- 2,737 Forest Service road records intersect the six states in the extract, including 444 that intersect WV. Segment counts do not represent unique roads. Roads include paved sections.
- 190 motorized trail segments in OH, PA, KY and VA. Class filters use individual agency attributes. Do not infer full-size vehicle authorization from a trail line. Check the current district MVUM, dates, signage, permits and closures.
- 13 WV Hatfield-McCoy operator map markers. Drive forwards the point to the WV router. A marker need not coincide with a legal vehicle entrance.
- Reference contains 187 Region II segments and six Maryland ORV lines. These historical third-party inventories are not routing sources. Consult the official operator maps and Maryland DNR. No off-road layer modifies the car graph.

## Rebuild

Use a fresh input folder outside git with Python 3, requests, shapely 2 and pyshp. Run tools/region_routes.py and tools/region_mvum.py from that folder. For repeated generation use your own OSRM service and respect upstream rate limits. Routing data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright) under ODbL, processed by OSRM. The route inputs are public city reference points. No user tracks are used.

Additional inputs for tools/regional.py

- counties.zip https://www2.census.gov/geo/tiger/GENZ2024/shp/cb_2024_us_county_500k.zip
- primary.zip https://www2.census.gov/geo/tiger/TIGER2025/PRIMARYROADS/tl_2025_us_primaryroads.zip
- hmt https://trailsheaven.com/front-page-map/?67
- w3 https://services.arcgis.com/hRUr1F8lE8Jq2uJo/arcgis/rest/services/Maryland_ORV_Trails/FeatureServer/2/query
- w4 https://services9.arcgis.com/HnL2SUtoTunnQDmX/arcgis/rest/services/Hatfield_McCoy_Trails_in_Region_II_Counties/FeatureServer/0/query

Fetch w3 and w4 with where=1%3D1&outFields=*&outSR=4326&f=geojson&maxAllowableOffset=0.00005. From android run `python tools/regional.py INPUT app/src/main/assets/ridge.gz`. Verify refreshed inputs, attribution and distribution rights before a public release. This preview uses the December 2026 snapshot. Daily Field Guide checks do not refresh these geometries.
