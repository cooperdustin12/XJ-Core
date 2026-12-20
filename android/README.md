> **Android 0.14.0** · [Field compass, bearing lock and sensor checks](COMPASS.md)

> **Android 0.13.3** · [Drive GPS, adaptive zoom and road captions](DRIVE_CONTEXT.md)

> **Android 0.13.2** · [County road comparison and required map build step](ROAD_COVERAGE.md)

> **Android 0.13.1** · Follow the [Atlas stabilization guide](ATLAS.md) including lane index generation.

> **Android 0.13.0** · See [Atlas](ATLAS.md) for offline satellite coverage, address lookup, terrain, lanes and required inputs.

> **Android 0.12.1** · See [offline streets](STREETS.md) for the required street assets, controls and checks.

> **Android 0.12.0** · Use the [Ridgeline guide](RIDGELINE-0120.md) for the current build and tests. The older Lab notes below are retained for reference.

# XJ Trail Lab 0.3.1
Standalone experimental package dev.xjcore.trail.lab. Field remains installed and retains its private data. Keep raw GPX out of Git.

## DragonOS
Extract Android Studio for Linux and run android-studio/bin/studio. Complete the wizard. Open the android folder as a Gradle project. Install SDK Platform 35 and Build Tools 35.0.0. Use the embedded JDK or JDK 17. Gradle sync needs internet. Pair your test device in Device Manager and press Run. Alternatively use ./gradlew :app:assembleDebug with the SDK configured. The APK appears under app/build/outputs/apk/debug.

The first test APK was built directly with Kotlin 2.0.20, SDK 35, AAPT2, D8, zipalign and apksigner because the Gradle plugin repositories were unreachable in the build environment. Gradle sync and device execution are unverified. The one-off test key is separate from Android Studio signing. Export before uninstalling to switch signatures. Uninstalling erases the private copy.

## Field 0.3 verification
1. Open XJ Trail Field outdoors. Start with precise location and notifications enabled. The app requires these so the session can be seen and stopped. No always-on location permission is requested.
2. Wait for several saved fixes. Note the count, then lock the screen and walk for two minutes. Open the app and check the count increased. Rotate once during recording.
3. Stand still for 15 seconds and use Stop & save from the notification. Confirm recording stops and remains stopped on reopening. Export locally before deleting. Never rely on this test build for navigation.
4. Check sample intervals from timestamps. A gap over 15 seconds starts a new GPX segment and contributes no straight-line distance. Extensions contain Android horizontal accuracy in meters and speed in m/s if available. No inferred speed is substituted.
5. Repeat without cellular data. Compare time to first fix, gaps and accuracy. Keep real coordinates local.

Stationary samples can inflate distance due to jitter. Time between fixes is requested at two seconds, with no minimum displacement. Tracking is user initiated. Force stop or OS process death can interrupt it. No auto-resume. Storage and rendering are still intended for short field tests.

## Host test with Kotlin CLI
    kotlinc app/src/main/java/dev/xjcore/trail/Track.kt checks/Check.kt -include-runtime -d /tmp/xj-check.jar
    java -jar /tmp/xj-check.jar

## Multiple trails and distance estimates
Back up the last track as GPX before upgrading. Complete two short walks without deleting either. Select Saved trails, open each, check time and fix count, then restart and repeat. The latest track stays in track.csv until the next session starts. Historical files remain in private storage until explicitly deleted. Export retains all accepted fixes. A fresh installation cannot import a prior GPX.

Raw distance omits gaps over 15 s. Adjusted distance also omits intervals where both endpoint speeds are zero and the reported horizontal uncertainty circles overlap. Missing speed, contradictory stationary readings and gaps count as unknown time. Nonzero speeds include slow crawls. Durations are estimates from first to last fix. This can miss motion during intervals and does not establish true distance.

## Field test 002 • anonymized
The operator confirmed a screen-locked walk on a Galaxy S26 Ultra with Wi-Fi and mobile data disabled. Field 0.2 recorded 97 fixes in 192.504 seconds. Largest gap 2.504 s. Offline status is operator-reported. Replaying the observations through 0.3 on the host gave 185.05 m raw and 180.25 m adjusted. This was a short test, not a battery endurance test. No raw track or location is included. Keep future GPX files outside Git.

## Lab 0.3.1
A large step within four seconds with both endpoint speeds zero is reconsidered for at most ten seconds and five more points. At least three strictly inward steps, overlapping adjacent uncertainty circles, zero speed throughout and a return to half the jump within the original uncertainty envelope are required. The distance estimate can therefore decrease after initially including an ambiguous jump. Raw GPX and the plotted trace are unchanged. Positive speed steps are never removed by this rule. Slow motion misreported as zero can still be misclassified.

### Offline replay
For single-segment field GPX exports with accuracy extensions, run from android with Kotlin CLI installed. Use a local path outside Git.

    kotlinc app/src/main/java/dev/xjcore/trail/Track.kt checks/*.kt -include-runtime -d /tmp/trail.jar
    java -cp /tmp/trail.jar dev.xjcore.trail.CheckKt
    java -cp /tmp/trail.jar dev.xjcore.trail.ReplayKt /path/to/walk.gpx

The operator confirmed a prolonged pause near the start of walk 004. Replays of walks 002 and 003 were unchanged. Walk 004 excluded one additional 10.19 m jump. This is a calibration case, not independent validation. Next test a stationary minute, a measured slow walk and a stationary minute. Compare the adjusted and raw distances and watch for false exclusions.
