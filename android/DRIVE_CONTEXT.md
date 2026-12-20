# Drive 0.13.3 (55)

Use the same [offline road bundle](ROAD_COVERAGE.md) as build 54. No new data files, permissions or subscriptions.

- At close zoom, the Near caption in Explore describes the map center. Drive uses the live phone position while following and the map center while browsing. It shows the closest named road segment within 35 m and a second name if the distances differ by 12 m or less. Roads can be parallel or vertically separated. This is a proximity hint only. It does not move the position or infer a junction. Unverified comparison lines, trails, unlabeled roads and names marked Restricted are excluded. Results depend on loaded detail tiles.
- During guidance the map widens at speed and tightens within 300 m and again within 120 m of the next maneuver. Scale changes are limited to 0.12 map units per update. Pinch for manual scale. Tap GPS to resume automatic follow. Panning suspends following.
- The bar above the map footer shows matched distance along the route. It turns gray when GPS is unavailable or the phone appears off route. Out-of-order fixes are ignored. Missing, stale or poor fixes pause instructions and reset consecutive off-route counts. An accepted update needs valid coordinates, a positive monotonic timestamp no more than six seconds old and reported accuracy within 25 m.
- Parked phone checks before release include disabling and restoring location, checking lane text clears, testing manual scale retention, rotating the device and comparing the Near caption with public signs. Keep hardware disconnected. No routing graph or road-data change.

Use the existing local Gradle fixture configuration and run :app:assembleDebug and :app:testDebugUnitTest. DriveContextTest covers synthetic GPS loss, recovery and reordered callbacks, proximity exclusions, zoom targets and a native Charleston caption render in app/build/near-roads.png.
