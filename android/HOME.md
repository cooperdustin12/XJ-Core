# XJ Home 0.9.5 preview

Use **Nearby** to choose one of ten categories. The picker identifies the search origin. Select **Saved → Recent** for recent destinations, **Menu → All West Virginia** for the statewide view, or **Music → Offline** for Campfire Sessions. The target icon centers on GPS.

Open **Menu** in the upper left for a grouped index. Its header displays the installed Android version name and build code. **About** adds the package and Android release. Copy version details includes no location or trip data. Close returns to the previous map state.

Tap **Dashboard** beside the map status to open the original configurable HUD. Android Back returns to the map. Live also provides Dashboard and Diagnostics. The dashboard requires no active trip for setup or Demo. Run `python3 checks/dashboard.py path/to/app.apk` to check entry points and packaging.

The launcher opens a shared offline WV map. Portrait places the panel below it. Landscape moves the panel alongside. Explore, Saved, Trails, Radio and Live share a viewport. The HUD, diagnostics, full radio guide, trail manager, detailed Drive and SOS remain dedicated screens with Android Back to return.

## Indoor acceptance checks

1. With Wi-Fi, mobile data and location off, search Charleston. Open the city result. Tap the local radio card and confirm that the map stays put. Check that the WV listings remain available offline.
2. Return to Explore. Double-tap and pinch to zoom. Hold to drop a pin. Save it, reopen it under Saved, then choose Fuel. The numbered markers correspond to results. Distances are straight-line distances from the displayed search origin. Pan and choose Search this area to refresh.
3. Try a signed decimal pair in latitude, longitude order. The map center is a browsing point. Only a recent GPS fix with reported accuracy within 25 m produces the blue marker. Missing speed, altitude and course should show dashes.
4. In Trails, import a GPX via Manage trails, return and tap its card. Switch to Radio and verify the trail stays visible. Hide it in Trails. In Live check the HUD and the unmodified diagnostics controls.
5. Check landscape layout and large text. Start a short recording only when ready. Verify the notification, Live readout and stop control. Leave the emergency dialer alone during checks.

The preview APK uses the separate package dev.xjcore.trail.wv.preview and a new signing certificate. Leave 0.7.4 installed to retain its private data. The preview starts with empty app storage. This build carries the existing December 2026 WV data and existing experimental routing logic. No network calls are needed to use the bundled data. External source links still require connectivity.

Run checks/ViewportCheck.kt with Viewport.kt and Routes.kt on the JVM. Also run tools/test_search.py with a temporary pin output path, checks/RoadCheck.kt against those pins, checks/nearby.py and checks/radio.py.
