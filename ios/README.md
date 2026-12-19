# XJ Homestead • iPhone and Android web preview 1

This is a separate static web application using the 0.11.6 atlas. No changes to Android, no vehicle diagnostics and no embedded location samples. This preview is for private testing. Check source and redistribution terms before publishing.

## Host once

Use the prepared Web folder in the ZIP. Serve its contents at a dedicated HTTPS origin or directory ending in a slash, with index.html as the directory index. Serve sw.js and scripts as JavaScript, .bin as application/octet-stream without Content-Encoding, and MP3s as audio/mpeg. Keep relative paths. Do not serve other repository files. Opening the HTML directly from Files will not install it.

On iPhone open the HTTPS address in Safari, choose Share → Add to Home Screen and enable Open as Web App if offered. Launch from the new icon while online. Choose More → Offline downloads → Download or resume. Keep it open until saved. Verify zero missing files and active worker, then close and reopen in airplane mode and search for Summersville Lake. Browser data may be evicted. If testing Android use the browser's Install or Add to Home screen action.

## Field checklist

- GPS requires permission. Test outdoors against a known location. The crosshair is the map center. A blue dot indicates a recent fix. Use Pin to share or save the crosshair. Home is a private saved waypoint. Saved → Export writes coordinates in plain JSON. Keep backups private.
- SOS opens contact actions. A current location requires a fix under 20 seconds old with reported accuracy within 50 m. Coordinates and a Maps link are included. Calls and messages need available service. Test sharing with a consenting contact only. Never test-call emergency services.
- Select a start pin and a destination for road previews. Check snapped endpoints and access independently. Search points, trail lines and terrain heights are approximate. Hunting records do not grant access. Verify current restrictions, weather, water conditions and closures. Carry independent navigation and communications.
- Trail recording requires the app to stay awake in foreground. Interrupted tracks may connect gaps. Speed dial, pins, tracks and forecasts are local to this installation. Forecast requests send rounded map coordinates to NWS. Internet stations contact third parties. No automatic telemetry upload.
- Radio guide is a reference snapshot. Verify current rules. Streams and device codecs vary. Music by Josh Woodward via Jamendo, https://www.joshwoodward.com under https://creativecommons.org/licenses/by/3.0/ . See Web/data/sources.txt and Atlas notices for map sources. © OpenStreetMap contributors https://www.openstreetmap.org/copyright .

## Rebuild and test

From ios run python3 pack.py /path/to/0.11.6/assets with the full Android build inputs including wv, radio.psv, world.db, relief, hiking, ridge, songs and campfire. Generated files are excluded from Git. Use a new cache version in both app.js and sw.js for a new release. Run python3 test.py with Playwright and Chromium installed or specify CHROME pointing to the executable.

This first pass lacks native background recording, full instruments and GNSS diagnostics, full Android layer controls, automatic agency feeds, multi-stop guidance and Android data import. No iPhone hardware tests yet. Do not rely on this as your sole navigation or emergency tool.
