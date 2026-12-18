# WV offline atlas · Preview 0.11.6

Choose Nearby for distance-ranked lists. Distances are straight-line estimates from the stated GPS or map reference. Search for a place name, street, city, cuisine or a combination like "pizza Charleston". Try "gas stations near me" or "parks in Charleston". Place details shows selectable contact information, hours and other available tags. Hours are stored as supplied and have no live status. A street result is a representative point along a street. A business pin can be at a building center or a mailing address. Verify entrances, conditions and access independently.

Layers controls three new overlays. Green labels cover parks and recreation, amber covers food and groceries, pink covers medical and public safety categories, blue covers miscellaneous services and tan covers landforms. Zoom in for more detail. Land use is approximate and implies no right of access. The original route graph, recorded trails, field guide and SOS dataset remain separate. SOS nearby queries retain the original directory row range. The existing base extract includes a border margin and some out-of-state features.

## Build inputs

Use an empty working folder outside Git. Copy the 0.11.5 assets/wv/search.db there as original.db. Use Python 3.12 with requests, osmium, pyarrow, duckdb, pyshp and shapely. All paths below assume tools are on PATH or invoked with their absolute path. The output folder must be the existing app/src/main/assets/wv. Preserve the original base tiles and attribution.

- wv.pbf from https://download.geofabrik.de/north-america/us/west-virginia-latest.osm.pbf (2026-12-17 snapshot). Map data © OpenStreetMap contributors under ODbL 1.0. https://www.openstreetmap.org/copyright
- counties.zip from https://www2.census.gov/geo/tiger/GENZ2024/shp/cb_2024_us_county_500k.zip
- names.zip from https://prd-tnm.s3.amazonaws.com/StagedProducts/GeographicNames/DomesticNames/DomesticNames_WV_Text.zip (USGS GNIS). Named features can represent a mouth or summit. Historical suffixes excluded.
- Save the following S3 response as places. https://overturemaps-us-west-2.s3.us-west-2.amazonaws.com/?list-type=2&prefix=release/2026-12-16.0/theme=places/
- Overture Maps Foundation places, 2026-12-16. Derived subset from Meta, Microsoft, Foursquare, AllThePlaces, Birdeye, BrightQuery, DAC, OpenTravel, PinMeTo, RenderSEO, Uberall and Overture. See https://docs.overturemaps.org/attribution/ and included Atlas-CDLA.txt and Atlas-Apache.txt. Licenses in input include CDLA-Permissive-2.0, Apache-2.0 and CC0-1.0.

Run places_remote.py then places_groups.py from the work folder. These use sparse files and HTTP byte ranges for that specific release layout. Expect 16 parquet partitions and 57 intersecting row groups. Revalidate offsets and schema before changing releases. Next run atlas_extra.py wv.pbf . then atlas_index.py . OUTPUT and atlas_finish.py OUTPUT/search.db. Only read trusted, locally generated pickle files. The compiled database is accessible by extracting assets/wv from the APK. It includes a derived OSM database under ODbL 1.0. No personal recordings were used.

The builder excludes Overture records marked temporarily or permanently closed and confidence below 0.6. Missing status does not imply open. County intersection is required for new directory records. Nearby matching is best effort. Similar names, alternate spellings, provider errors and out-of-date business locations can still generate duplicates. 251,679 directory records include addresses, roads, landforms and businesses. The 37,877 label candidates are displayed selectively. The APK contains 755 supplemental context tiles. Changing the bundled search database requires a new on-device filename for existing installs.
