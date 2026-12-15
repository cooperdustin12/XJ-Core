# WV Field guide • Preview 0.10.8

Menu → Field guide. Select a pin or use map center. Search Hunting for Summersville, open the record, check Rules and show it on the map. Switch to Ramps and verify the previous overlay disappears. Layer off clears the selection. Check Local with and without terrain. Save a test catch in My spots, reopen offline and delete it. Gauge refresh requires connectivity. Cached stage is relative to station datum, never water depth.

## Interpretation

107 WMAs have affirmative hunting prospects. Four remain separate for review. Unknown NoHunting is insufficient evidence. Six District 6 entries use the [agency listings](https://wvdnr.gov/lands-waters/wildlife-management-areas/district-6-wildlife-management-areas/). Managed areas may include leases. Generalized polygons cannot establish ownership, access, legal seasons or closures. Check posted signs and current agency maps. The combined New River Gorge outline cannot identify preserve hunting zones. Consult [NPS hunting maps](https://www.nps.gov/neri/planyourvisit/hunting-area-maps.htm). See [Summersville WMA](https://wvdnr.gov/wp-content/uploads/2022/11/SummersvilleWMA_11x17.pdf). Sun and moon estimates are for planning only.

## December 2026 snapshot

Run `python tools/field.py INPUT app/src/main/assets/wv` from android with Shapely installed. Generated regional assets ship in the APK. Refresh counts and review changed attributes before replacing. Run checks/FieldGuideCheck.kt against the compiled classes from android and the API 35 PinButtonsTest suite.

WVDNR GeoJSON from https://services9.arcgis.com/SQbkdxLkuQJuLGtx/arcgis/rest/services/West_Virginia_ followed by service suffix and /FeatureServer/layer/query with all fields, EPSG 4326, six decimals, all features. Input filename ends with layer number.

- data1_14 Wildlife_Management_Areas
- data3_33 Stocked_Trout_Streams
- data4_29 Public_Fishing_Lakes
- data9_16 State_Forests
- data15_18 State_Parks
- data17_28 Public_Fishing_Access_Sites

stock2 uses the [WVDNR stocking page](https://wvdnr.gov/fishing/fish-stocking/) public CSV export. January 5 through October 30, 2026 only. Reports are historical, schedules omitted.

USGS https://api.waterdata.usgs.gov/ogcapi/v0/collections/ with state_code=54, limit=10000 and f=json. f5 uses monitoring-locations/items and g1 uses latest-continuous/items with parameter_code=00065. Match by station ID.

GeoJSON envelope -82.7,37.1,-77.7,40.65 in EPSG 4326, intersects. Retain whole intersecting units where supplied.

- basin https://hydro.nationalmap.gov/arcgis/rest/services/wbd/MapServer/5/query all fields, maxAllowableOffset 0.0004
- forests https://apps.fs.usda.gov/arcx/rest/services/EDW/EDW_BasicOwnership_01/MapServer/0/query ownerclassification and forestname, maxAllowableOffset 0.0002

## 0.10.9 • Updates

Open Field guide → Updates. Daily checks default to on and use any connected network. Initial and overdue checks are queued on launch. Android JobScheduler persists jobs across reboot and can delay them. Automatic checks skip successful feeds younger than 23 hours. A complete download failure requests retry with exponential backoff. The manual button works independently. Disabling cancels scheduled jobs. A manual check already in progress can finish.

- USGS latest-continuous as above for 00065 (stage), 00060 (discharge), 00010 (water temperature). Display matches by USGS station ID in the bundled catalog. Newer observations supersede older ones. Local times include zone. Single-station stage checks remain separate.
- WVDNR stocking sheet CSV, retaining dated historical entries from 2026 onward. Historical entries remain if removed upstream. News headlines from https://wvdnr.gov/feed/ link to the agency.
- Network calls for these five feeds use statewide requests. No GPS or journal contents are included. External pages need service. No background location access added.
- These checks do not update regulations, access boundaries, closures, swimming advisories or bacterial sampling. Always check local current conditions.

For optional API 35 fixture tests set the JVM property wv.samples to the filename prefix of raw agency responses suffixed 00065, 00060, 00010, news and stock. Device test by refreshing on Wi-Fi, reopening offline, checking saved timestamps, disabling and enabling daily checks and verifying an Android scheduled run after reconnecting.
