# XJ Trail 0.1.0-dev
Field 0.2 runs separately from XJ Trail 0.1. One track, foreground location service, local storage, no internet permission. Never commit real GPX files.

## DragonOS
Extract Android Studio for Linux and run android-studio/bin/studio. Complete the wizard. Open the android folder as a Gradle project. Install SDK Platform 35 and Build Tools 35.0.0. Use the embedded JDK or JDK 17. Gradle sync needs internet. Pair your test device in Device Manager and press Run. Alternatively use ./gradlew :app:assembleDebug with the SDK configured. The APK appears under app/build/outputs/apk/debug.

The first test APK was built directly with Kotlin 2.0.20, SDK 35, AAPT2, D8, zipalign and apksigner because the Gradle plugin repositories were unreachable in the build environment. Gradle sync and device execution are unverified. The one-off test key is separate from Android Studio signing. Export before uninstalling to switch signatures. Uninstalling erases the private copy.

## Field 0.2 verification
1. Open XJ Trail Field outdoors. Start with precise location and notifications enabled. The app requires these so the session can be seen and stopped. No always-on location permission is requested.
2. Wait for several saved fixes. Note the count, then lock the screen and walk for two minutes. Open the app and check the count increased. Rotate once during recording.
3. Stand still for 15 seconds and use Stop & save from the notification. Confirm recording stops and remains stopped on reopening. Export locally before deleting. Never rely on this test build for navigation.
4. Check sample intervals from timestamps. A gap over 15 seconds starts a new GPX segment and contributes no straight-line distance. Extensions contain Android horizontal accuracy in meters and speed in m/s if available. No inferred speed is substituted.
5. Repeat without cellular data. Compare time to first fix, gaps and accuracy. Keep real coordinates local.

Stationary samples can inflate distance due to jitter. Time between fixes is requested at two seconds, with no minimum displacement. Tracking is user initiated. Force stop or OS process death can interrupt it. No auto-resume. Storage and rendering are still intended for short field tests.

## Host test with Kotlin CLI
    kotlinc app/src/main/java/dev/xjcore/trail/Track.kt checks/Check.kt -include-runtime -d /tmp/xj-check.jar
    java -jar /tmp/xj-check.jar
