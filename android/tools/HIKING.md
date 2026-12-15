# Offline hiking inventory for preview 0.11.4

Run hiking.py as described in its docstring with a fresh cache directory and the 55 WV county polygons (GeoJSON in longitude, latitude with NAME). Rebuild before packaging. Keep the downloaded pages together for repeat builds since USFS object IDs may change between publications.

Source is the [USFS National Forest System trail layer](https://apps.fs.usda.gov/arcx/rest/services/EDW/EDW_TrailNFSPublish_01/MapServer/0). The published geometry is generalized at query time. The build clips to the WV county union. It retains explicitly managed pedestrian records without conflicting restriction or discouragement fields, groups by USFS trail control number and metadata, merges connected segments, and skips fragments under 25 meters. Mileage is an estimate over retained geometry. Distinct control numbers can share a name or overlap. Dates describe management and do not guarantee access. Confirm trailheads and current orders with the forest.

This snapshot contains 230 records with 227 distinct display names across 11 counties. Scope excludes comprehensive state park, municipal, and NPS trail networks. The first point on the longest section serves as a search reference only. Never use it to infer parking or a driveable trailhead.
