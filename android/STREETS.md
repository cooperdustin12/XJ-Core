# XJ Drive Local 0.12.1 (51) · Offline street detail

Open Explore, pan to a town or choose a result and tap **Block**. This centers on the current map center, stops following GPS and enables street detail. Use Layers → Street detail to hide symbols. The setting is shared with Drive. Zoom out to return to the general map. Existing search, road routing and posted-access rules are unchanged.

## Reading the map

- Look for one-way arrows, bus stops (B) and signal locations at 0.65 display units per meter. Arrows follow explicit mapped one-way tags. Amber dots mark the presence of a signal. They do not represent a live phase.
- Crossings (stripes), stop signs (red dots) and selected entrances (green doors) appear from 1.25 units per meter. Numbers appear from 1.65. Block sets 3.0. At close zoom, roads receive stronger casings and labels can anchor on visible segments even if both endpoints are offscreen.
- Features use mapped coordinates. Building numbers use an interior point, which can differ from an entrance. No interpolation or address guessing. Labels can be suppressed to avoid collisions. Data gaps, duplicates, changed signs and access restrictions are possible. Use posted signs. No street photography, live traffic, address geocoding or vehicle integration is included.

## Inputs and limits

Map data © OpenStreetMap contributors, [ODbL 1.0](https://www.openstreetmap.org/copyright). The derived street database can be extracted from assets/wv/streets in the APK. The inherited base tiles report December 13, 2026. The [Geofabrik West Virginia extract](https://download.geofabrik.de/north-america/us/west-virginia.html) used for this overlay reports December 17, 2026 at 21:20:51 UTC. The four-day difference can produce local mismatches. Counts include the extract margin and may include overlapping objects. They are neither unique addresses nor an estimate of statewide completeness.

| Record type | Count |
| --- | ---: |
| Node and building house numbers | 42,003 |
| Signal nodes | 2,100 |
| Crossings | 9,937 |
| Stop signs | 2,032 |
| Entrance nodes | 1,131 |
| Bus stops | 301 |
| One-way arrow positions | 65,480 |

The one-way generator samples along eligible ways, respects reverse direction and omits flagged conditional directions and explicitly private or prohibited motor access. It does not resolve all turn, lane, time, vehicle or access restrictions. The routing graph stays separate.

## Build and verify

Follow [the Local build guide](RIDGELINE-0120.md) for JDK, Gradle, original assets and test fixtures. Retain this branch's tracked HUD. Use the default debug build for Local. The historical sideBySide property selects Preview identity and label but does not supply the original signing key. Do not install that variant over Preview.

Use Python 3.12 with osmium 4.4.0 and Shapely 2.2.0. The trusted PBF SHA-256 is `85b0aae5473a8ca7ec586473f6ca4e78dfc060011155c45733548bda40e6477d`. Set WV_PBF and PREVIEW_APK to trusted input paths. Use an empty destination for generation. A fresh extract requires reviewing counts and replacing the pinned digest after validation.

```sh
python3 checks/street_generation.py
python3 tools/streets.py "$WV_PBF" app/src/main/assets/wv/streets
./gradlew --max-workers=1 -Pkotlin.compiler.execution.strategy=in-process :app:assembleDebug
apk=app/build/outputs/apk/debug/app-debug.apk
python3 checks/package_assets.py "$apk"
python3 checks/street_assets.py "$apk" "$PREVIEW_APK"
./gradlew --max-workers=1 :app:testDebugUnitTest
```

The street audit pins the index digest, verifies all 557 gzip tile digests, decodes every record and checks its cell. It compares inherited assets except the intentionally changed HUD with the independently pinned Preview APK. The UI render test writes app/build/street-preview.png using Android native graphics under Robolectric. It is a Charleston test block, not a hardware screenshot. Review controls, text sizes, GPS transitions, physical-device performance and real street features before release.

Tiles are keyed by floor(latitude × 10) and floor(longitude × 10). Each XJS1 stream contains a kind byte, signed big-endian latitude and longitude in millionths of a degree, one byte of UTF-8 length and the text. A single 255 byte ends the stream. Only close zoom requests street data. Eight decoded tiles are cached on the background map worker.
