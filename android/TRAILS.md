# Trails 0.5.0 • offline Android preview

Use Trails → Import GPX for a saved track or route, or stop a recording and choose Save trip. Extract track.gpx first if you have a session ZIP. Select a name and one of six colors. Edit changes name and color. Delete removes only the saved path. Manage the original session separately in Diagnostics. No account, network or downloaded basemap required.

## Following

Select a path. Reverse swaps the trailhead and endpoint before you start. Follow requests precise GPS while this screen is visible. The north-up arrow is an absolute bearing. The initial target is the start circle, even if intervening terrain or access is impassable. The square is the finish. Within 16 m, guidance switches to a point about 24 m ahead on the trace. The arrow points up for north, right for east. It does not track phone orientation. Bend hints compare the next two route sections. Verify forks independently. Overlays show nearby routes within the selected view and never create connections. Close up centers a local view on the user. Layers toggles other traces.

Guidance withholds arrows on stale or poor GPS, recorded segment breaks and large deviations. After a missed section, inspect the overview. The progress window is deliberately limited to reduce jumps between switchbacks and can lose the route after extended GPS interruptions. Restart from a known endpoint if needed. No offline road search, road legality checks, terrain, background directions or reliable recovery guarantee. Use independent navigation and test on a familiar route first.

## Storage and checks

Each .xjr file stores a name, color and 9 bytes per point (two signed coordinates in 1e-7 degrees and one segment flag). Limit 100,000 points per trail. Paths contain private location data. Keep a GPX backup before deleting any original. Only GPX track and route points are imported. Session ZIPs and motion CSVs are separate. This preview uses dev.xjcore.trail.routes and does not access another package's files.

Compile Routes.kt with checks/RouteCheck.kt for standalone geometry and persistence checks. Optional input files contain one latitude,longitude pair per line. Never commit real field recordings.
