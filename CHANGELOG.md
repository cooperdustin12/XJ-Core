# XJ-Core change history

This log starts with the Android workspace recovery. For earlier versions see [imported snapshots](CONTRIBUTING.md) and Git history. Append dated entries with the component, version, code reference, decisions, validation and remaining work.

## 2026-12-19 · Android 0.11.10 (49)

[677d249](https://github.com/cooperdustin12/XJ-Core/commit/677d2491345e15ef1289ad7362ea70f9c834b4ab) changed nearby store candidate selection and distance ranking. The release reuses the prior offline directory. See [search validation](https://github.com/cooperdustin12/XJ-Core/blob/677d2491345e15ef1289ad7362ea70f9c834b4ab/android/PLACES-01110.md).

## 2026-12-20 · Android workspace recovery and verification

- Located the repository and cloned the Android branch. Installed verified SDK Platform 35 and Build Tools 35.0.0 alongside API 37. Used installed JDK 17 and the project wrapper. No application version change.
- Started rebuilding public data from the December 17 map extract, 57 place-data groups and agency inputs. Corrected a 231 versus 230 hiking-record difference using the documented Census source. When the original Preview became available, verified its signature and tracked assets, then restored its entire asset set. Kept regeneration outputs separate.
- Set aside the initial build after detecting nine expanded gzip assets with missing extensions. A local merge step restored original paths and bytes. A local compiler override enabled Java file APIs for host tests. A separate application ID and label protect Preview data because the signing keys differ.
- Verified two builds and two 52-test runs with no skips. Confirmed asset equality, archive integrity and entry-level reproducibility. Legacy check failures, local workarounds, artifact hashes and remaining device limitations are recorded in [PROJECT_STATUS.md](PROJECT_STATUS.md).
- Added shared project documentation and README navigation. No Android application sources, binaries, private data or signing keys were committed.

Next work is tracked in [ROADMAP.md](ROADMAP.md).

## 2026-12-20 · Shared engineering reviews

Codex added reciprocal review instructions and a dated review log in [HANDOFF.md](HANDOFF.md). Both engineering partners should compare published changes before starting work and before publishing updates. Documentation only. The Android version remains 0.11.10 (49).

## 2026-12-20 · Android 0.12.0 (50) candidate

[PR #8](https://github.com/cooperdustin12/XJ-Core/pull/8) · [799642a](https://github.com/cooperdustin12/XJ-Core/commit/799642a0edbc11de88c1ec8579a5e8fa9e83e608) · [Build and test guide](https://github.com/cooperdustin12/XJ-Core/blob/799642a0edbc11de88c1ec8579a5e8fa9e83e608/android/RIDGELINE-0120.md)

- Kept the existing native diagnostics, recorder and offline HUD. Added a background elevation reader and a rotatable 3D view with approximately 50 m contour intervals. Selected map pins take priority over the panned center. The static terrain stays separate from the north-up recording trace.
- Added GPS uncertainty and direct compass ranges. Suppressed bearings inside the uncertainty circle. Added guards for corrupt HUD preferences and stale speed readings.
- Integrated Local debug identity, preservation of compressed assets and host-test compatibility into the project. Updated browse-index and multi-DEX checks. Added package digest verification, browser interaction tests and nine JVM tests.
- See [status](PROJECT_STATUS.md) for measured results. Physical phone validation and hardware work remain pending.

## 2026-12-20 · Android 0.12.1 (51) · [PR #11](https://github.com/cooperdustin12/XJ-Core/pull/11) · [data and build notes](https://github.com/cooperdustin12/XJ-Core/blob/ca7d34eae24be45d14f18caacdfcf8da5ffc2908/android/STREETS.md)

Explore and Drive now show offline WV house numbers, crossings, signals, stops, entrances, bus stops and explicit one-way arrows at close zoom. Block zoom keeps the center and pauses following. The layer uses mapped features only. Routing and address search are unchanged. Chose locally generated gzip tiles so the overlay works offline without downloading data while driving. Adjusted road and business labels, corrected debug labels, clarified phone GPS uncertainty and restored HUD terrain after reload following #10.

Clean debug build succeeded. All 66 Android unit and Robolectric tests passed, including a downtown Charleston render and HUD terrain replay. Synthetic street generation checks passed. Verified APK signature against Local, ZIP integrity, alignment, unchanged Preview assets outside the HUD and new street layer, and all 557 street tile hashes. Validate Local on a physical phone before release. Check dense and rural blocks against independent references, label overlap, one-way direction, layer toggling, follow recovery, GPS uncertainty, screen-off recording, battery and heat. Keep Jeep and ESP32 disconnected.

## 2026-12-20 · Android Atlas 0.13.0 (52) · [PR #13](https://github.com/cooperdustin12/XJ-Core/pull/13) · [Atlas guide](https://github.com/cooperdustin12/XJ-Core/blob/26d8d1551c72b20827691f73c93dad313bc0df76/android/ATLAS.md)

Adds offline number and street lookup for 41,785 records, oblique buildings, 50 ft close contours, 15,295 track and forest road features, and 821 mapped lane approaches. Drive filters by fix quality, upcoming route geometry and conflicting matches. The HUD projects up to 350 footprints onto sampled terrain and can recenter during recording. Local generators keep bulk data outside Git. Satellite covers the Charleston region in 99 tiles from October 22, 2026. Contains modified Copernicus Sentinel data 2026. Most heights are symbolic. Map tags cannot confirm access or actual lane position. No Jeep or ESP32 connection.

OpenJDK 17, Gradle 8.11.1, SDK 35, single worker with local sample and trip fixtures. Initial test compilation missed a lane helper added during the build. Rebuilt the finished tree with ./gradlew :app:clean :app:assembleDebug :app:testDebugUnitTest. All 70 tests passed with 68 Kotlin warnings. Chromium controls passed at three viewport sizes. Verified projected HUD rendering, rotation and missing data with 350 buildings. Checked the signed Local APK, alignment, ZIP, asset digests, pinned Preview comparisons, street tiles and 861 Atlas files. Physical checks remain open.

## 2026-12-20 · Android Atlas 0.13.1 (53) · [PR #16](https://github.com/cooperdustin12/XJ-Core/pull/16) · [Atlas guide](https://github.com/cooperdustin12/XJ-Core/blob/904fcebc68a4079008ada0f67f565721a8cac398/android/ATLAS.md)

Follow-up to #15. Mapped address matching preserves word order and distinct nearby points. Only the final alphabetic word supports prefixes of three or more letters. The inherited business directory remains separate. Drive reads a complete 821-record index independent of map position and suppresses multiple approach matches. Generate it with python3 tools/lane_index.py before building. The APK audit reconstructs the rows from pinned tiles. Satellite images decode on demand with a separate 4 MiB cache per map plus active viewport references. Map status identifies imagery date, edges and missing coverage.

OpenJDK 17, Gradle 8.11.1, SDK 35, single worker, local samples and trip fixtures. Initial builds failed Kotlin's mutable bitmap check. Captured the bitmap locally and ran ./gradlew :app:clean :app:assembleDebug :app:testDebugUnitTest. Assembly succeeded with 68 Kotlin warnings. One test wrongly expected a two-letter prefix. Tested both sides of the cutoff and reran assembly and all tests. All 75 Android tests passed, including address selection to map, regional fixtures and cross-tile ambiguity. python3 -B checks/lane_index_test.py passed the original and five invalid fixtures. Verified Local signer, alignment, ZIP integrity, all 3,163 asset digests and pinned baseline checks. Physical checks remain open.

## 2026-12-20 · Android Road coverage 0.13.2 (54) · [PR #19](https://github.com/cooperdustin12/XJ-Core/pull/19) · [County table and method](https://github.com/cooperdustin12/XJ-Core/blob/b65fc6818f5c5f471fcdf81f89e60462720bc379/android/ROAD_COVERAGE.md)

Restores 75,645 distinct named local segments at intermediate zoom from the existing OSM atlas. Drive shows phone horizontal uncertainty. Explore has an optional violet comparison of 2025 Census lines. No changes to routing, search data, GPS sampling, Google services or vehicle integration. Generate the new assets with tools/road_coverage.py before Gradle. Includes a 55-county aggregate report and an offline interactive map generator.

OpenJDK 17, SDK 35, Gradle 8.11.1, one worker, local trip and sample fixtures. First combined run disconnected during Kotlin compilation (exit 143). Repeated ./gradlew :app:assembleDebug :app:testDebugUnitTest. All 77 Android tests passed including the Smithers-area layer comparison and review visibility. 68 Kotlin warnings remain. Verified Local signer, alignment, ZIP and 3,915 packaged assets including 751 pinned road tiles. Checked 55 report links and rows and exercised Kanawha navigation in Chromium. Phone tests pending.

## 2026-12-20 · Android Drive 0.13.3 (55) · [PR #21](https://github.com/cooperdustin12/XJ-Core/pull/21) · [Usage and verification](https://github.com/cooperdustin12/XJ-Core/blob/e299866289a3227810f5882bbe024ee0079c2d49/android/DRIVE_CONTEXT.md)

Drive varies scale with speed and turn distance until manual pinch. GPS resumes follow. A progress strip shows matched route distance. Stale, invalid or poor fixes pause guidance and reset consecutive misses. Late callbacks are ignored. Explore and Drive use loaded road geometry for proximity captions without moving the phone fix. No new data, permissions, routing or vehicle changes. OpenJDK 17, SDK 35, Gradle 8.11.1, one worker and local trip/sample fixtures. Ran ./gradlew :app:assembleDebug and :app:testDebugUnitTest. 82 tests passed including simulated Drive recovery, late fixes and a native Charleston render. 68 Kotlin warnings remain. The shell exited 143 after Gradle logged success. Ran package verification separately and confirmed XML totals, Local signer, ZIP, alignment, asset hashes and pinned datasets. Phone checks pending.

## 2026-12-20 · Android Field compass 0.14.0 (56) · [PR #23](https://github.com/cooperdustin12/XJ-Core/pull/23) · [Sensor design and field checks](https://github.com/cooperdustin12/XJ-Core/blob/e607369f4fb9dc377b7ab2663b1a28329f2e9be9/android/COMPASS.md)

Instruments opens on Compass. Motion previously rejected upright phones and lacked display rotation correction. HUD previously showed travel course only. Shared foreground sensing now uses rotation vector or gravity and magnetic field, filters angular wrap, and selects screen top or rear camera axis by tilt. The dial offers local magnetic bearing lock, sensor diagnostics and optional GPS-based true north. The dashboard labels magnetic heading separately from GPS course. Existing terrain, routing and recording data remain unchanged. OpenJDK 17, SDK 35, Gradle 8.11.1, one worker and local trip/sample fixtures. Ran ./gradlew :app:assembleDebug and :app:testDebugUnitTest. First test process exited 143 before XML completion. An independent rerun passed all 90 tests, including eight compass tests covering 96 rotation cases, fallback, mount axis, stale data, wrap and native dial rendering. Both HUD browser suites passed at three sizes each. Verified Local signer, alignment, ZIP and 3,915 asset digests. 68 Kotlin warnings remain. Phone checks pending.

## 2026-12-21 · USB bench H1 · Partial

[Issue #26](https://github.com/cooperdustin12/XJ-Core/issues/26) has the disconnected baseline. No USB serial adapter was present. ESP-IDF and esptool were not found. Verify A then B separately before any further bench activity. Android remains on its own branch.

## 2026-12-21 · H1 board A enumeration

[H1 #26](https://github.com/cooperdustin12/XJ-Core/issues/26) · Board A added one CP210x UART bridge. The cable carries data and the account has read/write permission. Verify B alone next and compare the by-id identities locally. Module markings and revisions remain unverified. ESP-IDF and esptool were not found.

## 2026-12-21 · H1 Board B USB comparison

[H1 #26](https://github.com/cooperdustin12/XJ-Core/issues/26) · Both USB bridges enumerated separately with read/write permission. The by-id names match. Keep A and B physically labeled and connect only one at a time. Confirm printed module and PCB markings before review. No unique chip identity established. ESP-IDF and esptool were not found.

## 2026-12-21 · H1 visual inventory (#26)

The operator confirmed both front photos show Board A. Its shield reads ESP32-S3-WROOM-1. Board B’s front and both PCB backs remain to be checked with power disconnected. N8R8 and PCB revisions remain unverified.

## 2026-12-21 · H1 paired inspection (#26)

Both boards carry 7SEMI branding and ESP32-S3-WROOM-1 shields. The backs are labeled A and B. A reads “7SEMI ESP32 S3” and B’s label partly covers the model text. No PCB revision or N8R8 suffix is clearly legible.

## 2026-12-21 · Hardware identification (#26)

H1 identification passed via native USB on both labeled boards with esptool 5.7.0. Distinct chip IDs verified privately. Each reported ESP32-S3 v0.2, 8 MB quad flash and 8 MB embedded PSRAM. PCB revisions unknown. A’s UART probe failed, B’s UART data path remains untested. Review #26 before H2.

## 2026-12-21 · Native USB bench builds

[H1.5 #34](https://github.com/cooperdustin12/XJ-Core/issues/34) · Both [isolated builds](bench/README.md) passed on DragonOS. H1 identity accepted in #26. No hardware runtime evidence yet. Review the Board A backup plan before any device access. Keep B disconnected. BLE remains a design proposal.

## 2026-12-21 · Bench review follow-up

[PR #36](https://github.com/cooperdustin12/XJ-Core/pull/36) · Host sanitizer and output guard tests passed locally, and both fresh ESP-IDF builds passed. The [package verification instructions](bench/README.md) bind seven files per build. ADB listed no device. Board A identity, security status and two private backup reads await explicit consent. No firmware write or wiring.

## 2026-12-21 · Board A recovery baseline

[Board A checkpoint](https://github.com/cooperdustin12/XJ-Core/issues/34) · Two private 8 MiB reads matched byte for byte and by SHA-256. Existing firmware uses two OTA slots. The proposed heartbeat package replaces the partition map with a single factory app. Review recovery and layout consequences before requesting separate write consent. No flash writes, wiring or runtime tests.

## 2026-12-21 · Board B recovery baseline

[Board B checkpoint](https://github.com/cooperdustin12/XJ-Core/issues/34) · Both boards now have two matching private 8 MiB reads each. Their six-partition maps match by type, subtype, offset and length, but the full images differ. Keep backups board-specific. Preserve B as the spare. No restoration tested or firmware written. Review A’s two-slot layout before any separate write decision.

## 2026-12-21 · Board A heartbeat trial

**Hardware hold.** The button-free reconnect produced repeated host USB over-current warnings and no usable console. Keep both boards disconnected. Inspect the cable, connectors, board and host port before any further power or test. Cause unknown. Startup and PSRAM remain unverified.

With explicit operator consent for A only, the reviewed H1.5-heartbeat bootloader, single factory partition map and app replaced the original bootloader, two-slot map and part of the first slot. All three files matched direct readback. Both original backups remain private. B untouched.

## 2026-12-21 · Offline acceptance

[Offline validation](bench/OFFLINE.md) · GPS replay through a Java reference consumer and storage fault injection passed locally. Android and the OBD simulator are unchanged. Hardware hold continues. No further power, wiring or firmware trial until fault resolution and separate authorization.

## 2026-12-21 · XJ1 transport and storage review

[Android Live UI #45](https://github.com/cooperdustin12/XJ-Core/pull/45) on #42 adds a phone GPS dial, 60-second history, portrait map toggle and isolated XJ1 signal test. Local 0.14.0 (56) debug assembly and all 96 Android tests passed with fixtures. Same signer. No installation or physical validation.

[Task #34](https://github.com/cooperdustin12/XJ-Core/issues/34) · GPS serialization and bounded consumer sessions are under review with [Android #42](https://github.com/cooperdustin12/XJ-Core/pull/42) and [logger #43](https://github.com/cooperdustin12/XJ-Core/pull/43). No BLE or navigation routing enabled. Keep both boards disconnected pending electrical clearance. Verify the same sources across branches before integration.

## 2026-12-24 · West Virginia weather

[Android weather #46](https://github.com/cooperdustin12/XJ-Core/pull/46) stacks on #45. Trial 0.14.1 (57) saves five Eastern dates for 55 West Virginia county reference points. A private statewide cache survives failed updates. The optional six-hour job sends fixed public coordinates. A rounded local lookup requires confirmation. Debug build and 100 host tests passed, including a captured public batch. Signing certificate matched build 56. Phone acceptance remains open. Hardware hold unchanged.
