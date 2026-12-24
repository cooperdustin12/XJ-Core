# Project status

Last verified **2026-12-24** · [Handoff](HANDOFF.md) · [Next work](ROADMAP.md)

## 2026-12-24 · West Virginia weather

[Android weather #46](https://github.com/cooperdustin12/XJ-Core/pull/46) stacks on #45. Trial 0.14.1 (57) saves five Eastern dates for 55 West Virginia county reference points. A private statewide cache survives failed updates. The optional six-hour job sends fixed public coordinates. A rounded local lookup requires confirmation. Debug build and 100 host tests passed, including a captured public batch. Signing certificate matched build 56. Phone acceptance remains open. Hardware hold unchanged.

## 2026-12-21 · XJ1 transport and storage review

[Android Live UI #45](https://github.com/cooperdustin12/XJ-Core/pull/45) on #42 adds a phone GPS dial, 60-second history, portrait map toggle and isolated XJ1 signal test. Local 0.14.0 (56) debug assembly and all 96 Android tests passed with fixtures. Same signer. No installation or physical validation.

[Task #34](https://github.com/cooperdustin12/XJ-Core/issues/34) · GPS serialization and bounded consumer sessions are under review with [Android #42](https://github.com/cooperdustin12/XJ-Core/pull/42) and [logger #43](https://github.com/cooperdustin12/XJ-Core/pull/43). No BLE or navigation routing enabled. Keep both boards disconnected pending electrical clearance. Verify the same sources across branches before integration.

## 2026-12-21 · Offline acceptance

[Offline validation](bench/OFFLINE.md) · GPS replay through a Java reference consumer and storage fault injection passed locally. Android and the OBD simulator are unchanged. Hardware hold continues. No further power, wiring or firmware trial until fault resolution and separate authorization.

## 2026-12-21 · Board A heartbeat trial

**Hardware hold.** The button-free reconnect produced repeated host USB over-current warnings and no usable console. Keep both boards disconnected. Inspect the cable, connectors, board and host port before any further power or test. Cause unknown. Startup and PSRAM remain unverified.

With explicit operator consent for A only, the reviewed H1.5-heartbeat bootloader, single factory partition map and app replaced the original bootloader, two-slot map and part of the first slot. All three files matched direct readback. Both original backups remain private. B untouched.

## 2026-12-21 · Board B recovery baseline

[Board B checkpoint](https://github.com/cooperdustin12/XJ-Core/issues/34) · Both boards now have two matching private 8 MiB reads each. Their six-partition maps match by type, subtype, offset and length, but the full images differ. Keep backups board-specific. Preserve B as the spare. No restoration tested or firmware written. Review A’s two-slot layout before any separate write decision.

## 2026-12-21 · Board A recovery baseline

[Board A checkpoint](https://github.com/cooperdustin12/XJ-Core/issues/34) · Two private 8 MiB reads matched byte for byte and by SHA-256. Existing firmware uses two OTA slots. The proposed heartbeat package replaces the partition map with a single factory app. Review recovery and layout consequences before requesting separate write consent. No flash writes, wiring or runtime tests.

## 2026-12-21 · Bench review follow-up

[PR #36](https://github.com/cooperdustin12/XJ-Core/pull/36) · Host sanitizer and output guard tests passed locally, and both fresh ESP-IDF builds passed. The [package verification instructions](bench/README.md) bind seven files per build. ADB listed no device. Board A identity, security status and two private backup reads await explicit consent. No firmware write or wiring.

## 2026-12-21 · Native USB bench builds

[H1.5 #34](https://github.com/cooperdustin12/XJ-Core/issues/34) · Both [isolated builds](bench/README.md) passed on DragonOS. H1 identity accepted in #26. No hardware runtime evidence yet. Review the Board A backup plan before any device access. Keep B disconnected. BLE remains a design proposal.

## 2026-12-21 · USB bench H1 · Identification passed, awaiting review

[H1 #26](https://github.com/cooperdustin12/XJ-Core/issues/26) · Both USB bridges enumerated separately with read/write permission. The by-id names match. Keep A and B physically labeled and connect only one at a time. Both boards carry 7SEMI branding and ESP32-S3-WROOM-1 shields. The backs are labeled A and B. A reads “7SEMI ESP32 S3” and B’s label partly covers the model text. No PCB revision or N8R8 suffix is clearly legible. H1 identification passed via native USB on both labeled boards with esptool 5.7.0. Distinct chip IDs verified privately. Each reported ESP32-S3 v0.2, 8 MB quad flash and 8 MB embedded PSRAM. PCB revisions unknown. A’s UART probe failed, B’s UART data path remains untested. Review #26 before H2.

## Android development candidate · Field compass 0.14.0 (56) · [PR #23](https://github.com/cooperdustin12/XJ-Core/pull/23) · [Sensor design and field checks](https://github.com/cooperdustin12/XJ-Core/blob/e607369f4fb9dc377b7ab2663b1a28329f2e9be9/android/COMPASS.md)

Local debug APK XJ-Drive-Local-0.14.0-56.apk in Downloads. SHA-256 `0afaf1e5636b911786723520c10a17c1053c602d68515440c5139cfea77f476c`.

Instruments opens on Compass. Motion previously rejected upright phones and lacked display rotation correction. HUD previously showed travel course only. Shared foreground sensing now uses rotation vector or gravity and magnetic field, filters angular wrap, and selects screen top or rear camera axis by tilt. The dial offers local magnetic bearing lock, sensor diagnostics and optional GPS-based true north. The dashboard labels magnetic heading separately from GPS course. Existing terrain, routing and recording data remain unchanged.

OpenJDK 17, SDK 35, Gradle 8.11.1, one worker and local trip/sample fixtures. Ran ./gradlew :app:assembleDebug and :app:testDebugUnitTest. First test process exited 143 before XML completion. An independent rerun passed all 90 tests, including eight compass tests covering 96 rotation cases, fallback, mount axis, stale data, wrap and native dial rendering. Both HUD browser suites passed at three sizes each. Verified Local signer, alignment, ZIP and 3,915 asset digests. 68 Kotlin warnings remain.

Check outdoor cardinal references, rotation, mount interference, true north fallback, permission changes, lock alignment and battery impact on the physical phone. No independent heading calibration or vehicle connection. Keep hardware disconnected pending bench checks.

## Prior Android candidate · Drive 0.13.3 (55) · [PR #21](https://github.com/cooperdustin12/XJ-Core/pull/21) · [Usage and verification](https://github.com/cooperdustin12/XJ-Core/blob/e299866289a3227810f5882bbe024ee0079c2d49/android/DRIVE_CONTEXT.md)

Local debug APK XJ-Drive-Local-0.13.3-55.apk in Downloads. SHA-256 `1781db637d1452f852e2d046eb44e6ff0a34e7188d0028a8bf95a2dd05bd17ca`.

Drive varies scale with speed and turn distance until manual pinch. GPS resumes follow. A progress strip shows matched route distance. Stale, invalid or poor fixes pause guidance and reset consecutive misses. Late callbacks are ignored. Explore and Drive use loaded road geometry for proximity captions without moving the phone fix. No new data, permissions, routing or vehicle changes.

OpenJDK 17, SDK 35, Gradle 8.11.1, one worker and local trip/sample fixtures. Ran ./gradlew :app:assembleDebug and :app:testDebugUnitTest. 82 tests passed including simulated Drive recovery, late fixes and a native Charleston render. 68 Kotlin warnings remain. The shell exited 143 after Gradle logged success. Ran package verification separately and confirmed XML totals, Local signer, ZIP, alignment, asset hashes and pinned datasets.

Check phone GPS loss and recovery, provider toggles, manual zoom retention and legibility on a parked device. Check near-road ambiguity at parallel streets and overpasses. Continue the county reference checks from #19 before routing edits. Keep Jeep and ESP32 disconnected.

## Prior Android candidate · Road coverage 0.13.2 (54) · [PR #19](https://github.com/cooperdustin12/XJ-Core/pull/19) · [County table and method](https://github.com/cooperdustin12/XJ-Core/blob/b65fc6818f5c5f471fcdf81f89e60462720bc379/android/ROAD_COVERAGE.md)

Local signed debug XJ-Drive-Local-0.13.2-54.apk in Downloads. SHA-256 `a22862b0723036bab6f36b4d867c9b4061bef8c3e229d9714644815aaabe200a`. XJ-Road-Coverage.html and CSV are local aggregate reports.

Restores 75,645 distinct named local segments at intermediate zoom from the existing OSM atlas. Drive shows phone horizontal uncertainty. Explore has an optional violet comparison of 2025 Census lines. No changes to routing, search data, GPS sampling, Google services or vehicle integration. Generate the new assets with tools/road_coverage.py before Gradle. Across all 55 WV counties, about 96.25% of sampled named reference length ran within 35 m of a packaged road or path. Parallel roads and aliases affect this measure. The 9,095 unmatched runs of 120 m or more require review. No geographic completeness claim.

OpenJDK 17, SDK 35, Gradle 8.11.1, one worker, local trip and sample fixtures. First combined run disconnected during Kotlin compilation (exit 143). Repeated ./gradlew :app:assembleDebug :app:testDebugUnitTest. All 77 Android tests passed including the Smithers-area layer comparison and review visibility. 68 Kotlin warnings remain. Verified Local signer, alignment, ZIP and 3,915 packaged assets including 751 pinned road tiles. Checked 55 report links and rows and exercised Kanawha navigation in Chromium.

Field-check the Montgomery and Smithers corridor, Charleston, Wheeling and rural Hampshire, Mingo and Lincoln. Verify discrepancies against WVDOT, current signs and access records before any routing changes. Test layer performance, GPS loss and reacquisition on a parked phone. Keep hardware disconnected pending bench review.

## Prior Android candidate · Atlas 0.13.1 (53) · [PR #16](https://github.com/cooperdustin12/XJ-Core/pull/16) · [Atlas guide](https://github.com/cooperdustin12/XJ-Core/blob/904fcebc68a4079008ada0f67f565721a8cac398/android/ATLAS.md)

Signed Local debug APK XJ-Drive-Local-0.13.1-53.apk in Downloads. SHA-256 `f62bbc665743338a6b35a9bcd86d66df6ac6ec00e9462f9e769d8f374d876baf`.

Mapped address matching preserves word order and distinct nearby points. Only the final alphabetic word supports prefixes of three or more letters. The inherited business directory remains separate. Drive reads a complete 821-record index independent of map position and suppresses multiple approach matches. Generate it with python3 tools/lane_index.py before building. The APK audit reconstructs the rows from pinned tiles. Satellite images decode on demand with a separate 4 MiB cache per map plus active viewport references. Map status identifies imagery date, edges and missing coverage.

OpenJDK 17, Gradle 8.11.1, SDK 35, single worker, local samples and trip fixtures. Initial builds failed Kotlin's mutable bitmap check. Captured the bitmap locally and ran ./gradlew :app:clean :app:assembleDebug :app:testDebugUnitTest. Assembly succeeded with 68 Kotlin warnings. One test wrongly expected a two-letter prefix. Tested both sides of the cutoff and reran assembly and all tests. All 75 Android tests passed, including address selection to map, regional fixtures and cross-tile ambiguity. python3 -B checks/lane_index_test.py passed the original and five invalid fixtures. Verified Local signer, alignment, ZIP integrity, all 3,163 asset digests and pinned baseline checks.

Validate on a physical phone alongside Preview. Compare signs, nearby business and road positions, address pins and lane approaches against independent references. Exercise stale GPS, off-route recovery, layer toggles and repeated HUD rotation. Measure heap, frame times, heat and screen-off battery. Keep vehicle hardware disconnected until bench review.

## Prior Android candidate · Atlas 0.13.0 (52) · [PR #13](https://github.com/cooperdustin12/XJ-Core/pull/13) · [Atlas guide](https://github.com/cooperdustin12/XJ-Core/blob/26d8d1551c72b20827691f73c93dad313bc0df76/android/ATLAS.md)

Local debug APK XJ-Drive-Local-0.13.0-52.apk (264 MiB) in Downloads. SHA-256 `5c1bd8551950731b0c1cfed9ae29e0e62ff97bd355119c88786805b2f5e42184`.

Adds offline number and street lookup for 41,785 records, oblique buildings, 50 ft close contours, 15,295 track and forest road features, and 821 mapped lane approaches. Drive filters by fix quality, upcoming route geometry and conflicting matches. The HUD projects up to 350 footprints onto sampled terrain and can recenter during recording. Local generators keep bulk data outside Git. Satellite covers the Charleston region in 99 tiles from October 22, 2026. Contains modified Copernicus Sentinel data 2026. Most heights are symbolic. Map tags cannot confirm access or actual lane position. No Jeep or ESP32 connection.

OpenJDK 17, Gradle 8.11.1, SDK 35, single worker with local sample and trip fixtures. Initial test compilation missed a lane helper added during the build. Rebuilt the finished tree with ./gradlew :app:clean :app:assembleDebug :app:testDebugUnitTest. All 70 tests passed with 68 Kotlin warnings. Chromium controls passed at three viewport sizes. Verified projected HUD rendering, rotation and missing data with 350 buildings. Checked the signed Local APK, alignment, ZIP, asset digests, pinned Preview comparisons, street tiles and 861 Atlas files.

Test Local on a physical phone before release. Compare signs, track access, address pins and elevation against independent references. Check GPS loss, screen-off recovery, HUD rotation, thermal load, tile memory, satellite edges and small-screen layer controls. Keep hardware disconnected pending the separate board and electrical review.

## Prior Android candidate · Android 0.12.1 (51) · [PR #11](https://github.com/cooperdustin12/XJ-Core/pull/11) · [data and build notes](https://github.com/cooperdustin12/XJ-Core/blob/ca7d34eae24be45d14f18caacdfcf8da5ffc2908/android/STREETS.md)

Local debug APK XJ-Drive-Local-0.12.1-51.apk (238 MiB) in Downloads. SHA-256 `67dcd007091bd32bb4fbda1c3fd058ce2e988a1d59108e8fc08173acdbd01d3f`. Source ca7d34e stacks on #8. Generated assets and binaries stay outside Git.

Explore and Drive now show offline WV house numbers, crossings, signals, stops, entrances, bus stops and explicit one-way arrows at close zoom. Block zoom keeps the center and pauses following. The layer uses mapped features only. Routing and address search are unchanged. The December 17 OSM extract is four days newer than the base map. Coverage varies. Tile checks establish package integrity only.

Clean debug build succeeded. All 66 Android unit and Robolectric tests passed, including a downtown Charleston render and HUD terrain replay. Synthetic street generation checks passed. Verified APK signature against Local, ZIP integrity, alignment, unchanged Preview assets outside the HUD and new street layer, and all 557 street tile hashes. Validate Local on a physical phone before release. Check dense and rural blocks against independent references, label overlap, one-way direction, layer toggling, follow recovery, GPS uncertainty, screen-off recording, battery and heat. Keep Jeep and ESP32 disconnected.

## Prior Android candidate · Ridgeline 0.12.0 (50)

[PR #8](https://github.com/cooperdustin12/XJ-Core/pull/8) · [799642a](https://github.com/cooperdustin12/XJ-Core/commit/799642a0edbc11de88c1ec8579a5e8fa9e83e608) · [Build and test guide](https://github.com/cooperdustin12/XJ-Core/blob/799642a0edbc11de88c1ec8579a5e8fa9e83e608/android/RIDGELINE-0120.md)

The Android candidate is on `feature/ridgeline-0120`. It builds as `dev.xjcore.trail.wv.local` by default in debug. It retains min SDK 26 and target SDK 35. Standard and Preview IDs are separate. The 0.11.10 snapshot below remains the comparison baseline.

- The offline HUD renders a static map-center or pin elevation surface, with rotation, approximate contours and trace switching. It uses the bundled elevation grid without network requests. Nearby results now show direct distance, direction and GPS snapshot uncertainty. No new survey or map data was introduced.
- Two API 35 Robolectric runs passed all 61 tests with no failures, errors or skips. Five browser sizes passed terrain, rotation and layout checks. Demo isolation, stale GPS, coverage fallback, HUD preferences and the three existing HUD controls checks passed. The geographic audit checked 251,678 records in 55 counties and 26 categories at three simulated origins. Six host tests, seven simulated vehicle scenarios, GPS parser checks and remote host CI passed.
- Clean build 50 APK SHA-256 `c0f29e869593834d518f32f77ecc01a7511eb53f0371c318cbfa4885d632854f`. Local signing certificate matches build 49. Signature, ZIP integrity, alignment, all 1,743 asset digests, 20 menu entries and dashboard checks passed. There are 68 Kotlin warnings. No hardware data was used.
- The updated project includes the local debug ID, gzip preservation and portable test source changes. Host fixture locations are supplied at test time. CLI Gradle was exercised on the restored machine. Studio GUI sync and a second-machine build remain unverified.
- No ESP32 or vehicle telemetry integration. ADB reported no connected device. Actual WebView rendering, battery use, sensor performance and background behavior remain open.

## Historical baseline · 0.11.10 (49)

| Component | Verified baseline |
| --- | --- |
| Default branch | GPS bench 0.5.0 at [047fd80](https://github.com/cooperdustin12/XJ-Core/commit/047fd802cff180b6c53a39d3c272463666bcfac6) before this documentation update |
| Android | [design/nearby-01110](https://github.com/cooperdustin12/XJ-Core/tree/design/nearby-01110) at [677d249](https://github.com/cooperdustin12/XJ-Core/commit/677d2491345e15ef1289ad7362ea70f9c834b4ab), version **0.11.10**, code **49** |
| Android configuration | [App module](https://github.com/cooperdustin12/XJ-Core/blob/677d2491345e15ef1289ad7362ea70f9c834b4ab/android/app/build.gradle), namespace `dev.xjcore.trail`, min SDK 26, target and compile SDK 35, Java and Kotlin target 17 |
| Build environment | Ubuntu 24.04.5, Android Studio 2026.2.3, OpenJDK 17, Gradle 8.11.1, AGP 8.9.1, Kotlin 2.1.20, Build Tools 35.0.0 |

The Android branch was 50 commits ahead of the pre-documentation main snapshot. The older Android README describes Lab 0.3.1. Use the module configuration for the Android version. The [latest assessed change](https://github.com/cooperdustin12/XJ-Core/blob/677d2491345e15ef1289ad7362ea70f9c834b4ab/android/PLACES-01110.md) ranks nearby stores against distant exact matches while retaining the previous directory.

## Build and signing

The working tree was clean after restoration. No tracked Android source or build files changed during recovery. A local Gradle init script and manifest overlay were required. A fresh clone alone cannot reproduce this build.

| App | Application ID | Evidence |
| --- | --- | --- |
| Standard | `dev.xjcore.trail.wv` | Declared in source |
| XJ Drive Preview | `dev.xjcore.trail.wv.preview` | Supplied APK matched the [expected certificate](https://github.com/cooperdustin12/XJ-Core/blob/677d2491345e15ef1289ad7362ea70f9c834b4ab/android/checks/preview.py) |
| XJ Drive Local | `dev.xjcore.trail.wv.local` | Debug build signed with a separate local key to isolate installed data |

Both APKs report 0.11.10 (49). The original preview signing key was unavailable. Local cannot update Preview in place. No phone data was migrated. The local manifest retains the same permissions, SDK levels and launcher activity. Its identity, debug flag and native-library extraction setting differ.

| Artifact | SHA-256 |
| --- | --- |
| Supplied Preview | `196996f00728605a76a95bb37dd6737f9ea90be0d08a035cb39734812f82e153` |
| Delivered Local | `9184de2e3788767c44e5882bbe76c3c6971050d985ed730b6060c1dc1fbe4bed` |
| Clean rebuild | `ee062e2ae2c1ec8c686ba7f0f6ed9591f305c1ba4db5ce8082285f4b37b12fbf` |

## Evidence and limitations

- Two successful builds, including a clean rebuild. Signature verification, ZIP integrity and alignment passed. All 1,743 assets matched Preview. All 1,758 uncompressed entry hashes matched between local builds. Archive order differed, so whole-file hashes differ.
- Robolectric API 35 passed **52/52 twice**, zero skipped or failed. Includes recording recovery, offline search, UI, public agency fixtures and a synthetic three-stop trip. No hardware emulator or phone execution was verified. ADB listed no device and KVM was unavailable.
- GPS parser, CSV and failed-write checks passed. Six host tests and seven simulated vehicle scenarios passed. HUD checks passed at widths 320, 375 and 824.
- Offline directory integrity passed for 251,678 records across all 55 WV counties. All 251,647 searchable titles matched. 31 contained no tokens. The generalized boundary check placed 1,809 records outside the outline. Review border coverage before filtering. These checks do not establish real-world accuracy.
- The restored catalog passed checks with 38,047 streams across 225 country codes. All ten packaged audio tracks passed verification. Water layers and radio data checks passed.
- The original nearby check failed on Food. An external check using the actual browse query passed 26 categories at three synthetic origins. The original menu and dashboard package checks failed on a three-DEX build. External copies scanning all DEX files passed. These tracked checks remain unresolved.
- Compilation produced 69 Kotlin warnings, mainly deprecations, including a redundant condition in Hud.kt at line 49. See [roadmap](ROADMAP.md) for release blockers.
