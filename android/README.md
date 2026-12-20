# XJ Trail 0.1.0-dev
Phone-only Android prototype. No internet permission, vehicle interface, background service or basemap. Android 8+ target, phone layout with two columns from 650 dp. Wide layout is experimental. Not an Android Auto app.

## DragonOS
Extract Android Studio for Linux and run android-studio/bin/studio. Complete the wizard. Open the android folder as a Gradle project. Install SDK Platform 35 and Build Tools 35.0.0. Use the embedded JDK or JDK 17. Gradle sync needs internet. Pair your test device in Device Manager and press Run. Alternatively use ./gradlew :app:assembleDebug with the SDK configured. The APK appears under app/build/outputs/apk/debug.

The first test APK was built directly with Kotlin 2.0.20, SDK 35, AAPT2, D8, zipalign and apksigner because the Gradle plugin repositories were unreachable in the build environment. Gradle sync and device execution are unverified. The one-off test key is separate from Android Studio signing. Export before uninstalling to switch signatures. Uninstalling erases the private copy.

## Field check
1. Open in portrait. The synthetic path has zero saved points and cannot export.
2. Outdoors, tap Start new trail, grant precise location while using the app, then tap Start again. Confirm the example clears. Wait for GPS accuracy of 35 m or better.
3. Walk 100 m with the screen awake and the app visible. Confirm that the point count grows. Tap Stop & save. The logger appends points to private storage as they arrive.
4. Reopen and compare point count. Export GPX to a local folder and verify it opens in your preferred viewer. GPX includes precise position and UTC timestamps. A cloud destination will receive this data.
5. After export, delete the private track. Rotate before starting a second test. Verify locking the phone ends recording when the activity stops. No automatic resume.

Only one trail is retained. The north-up sketch auto-scales and connects points across outages. GPS noise can inflate distance. Use short walks only. File operations and drawing run on the UI thread. Do not depend on this for navigation. Report counts and symptoms without sharing personal coordinates.

## Host test with Kotlin CLI
    kotlinc app/src/main/java/dev/xjcore/trail/Track.kt checks/Check.kt -include-runtime -d /tmp/xj-check.jar
    java -jar /tmp/xj-check.jar
