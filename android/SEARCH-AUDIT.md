# Search audit • 0.11.3

The WV directory, Field Guide, regional place index and route browser had separate search paths. Before this change, 1,012 of 1,384 field records had no case-insensitive exact title match in the WV directory. This measures a naming and coverage gap. It does not mean that 1,012 features were physically missing from the basemap.

| Field group | Records | Missing exact directory title |
|---|---:|---:|
| Fishing access | 278 | 227 |
| Boat ramps | 237 | 164 |
| Lakes | 130 | 85 |
| Trout | 160 | 112 |
| Gauges | 174 | 174 |
| Watersheds | 175 | 94 |
| Counties | 55 | 52 |
| WMAs with prospects | 107 | 64 |
| Other WMAs | 4 | 2 |
| NPS | 6 | 1 |
| State parks | 36 | 17 |
| State forests | 9 | 8 |
| National forest groups | 2 | 2 |
| Wilderness | 9 | 8 |
| Refuges | 2 | 2 |

## Behavior

- Explore merges field results with the local full-text search. An exact lake result opens a fitted map and lists name-matched access points. A same-name reservoir reference inside that lake polygon is suppressed. A same-name point elsewhere stays searchable unless within the general 30 m duplicate tolerance.
- Drive and Regional trip planning use access points for lake destinations. General map references are excluded from new direct driving choices. Existing saved pins and manually entered coordinates remain user-managed.
- Regional route filtering remains a filter. It offers a separate WV map search action. The trip picker keeps offline six-state towns and coordinates and adds WV directory matches.
- Field Guide retains category filters. An empty field category offers a WV map search. Common question wording and WV suffixes are normalized.
- Named access points are leads. Their mapped coordinates can be near the shore or inside a park. They do not establish entrance locations, road conditions or operating hours.

## Checks

Run checks/index_audit.py, checks/nearby.py and checks/waters.py from android with the generated assets. Run PinButtonsTest on Robolectric API 35 with the documented public fixtures. The suite exercises all Field Guide titles against their indexed coordinates, plus Summersville Lake through Explore, Drive, Regional and Field Guide. It checks Battle Run and the state park address from [West Virginia State Parks](https://wvstateparks.com/parks/summersville-lake-state-park/).

This does not individually validate every facility against current field conditions or simulate every screen interaction on hardware.
