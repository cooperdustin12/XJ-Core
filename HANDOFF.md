# XJ-Core handoff for ChatGPT and development tools

**Last verified 2026-12-24.** Read the latest [status](PROJECT_STATUS.md), [change history](CHANGELOG.md), [roadmap](ROADMAP.md) and [working agreement](AGENTS.md) on main before continuing. Check newer commits and PRs for work since this entry.

## 2026-12-24 · West Virginia weather

[Android weather #46](https://github.com/cooperdustin12/XJ-Core/pull/46) stacks on #45. Trial 0.14.1 (57) saves five Eastern dates for 55 West Virginia county reference points. A private statewide cache survives failed updates. The optional six-hour job sends fixed public coordinates. A rounded local lookup requires confirmation. Debug build and 100 host tests passed, including a captured public batch. Signing certificate matched build 56. Phone acceptance remains open. Hardware hold unchanged. Read android/WEATHER.md on the feature branch before field testing.

## 2026-12-21 · XJ1 transport and storage review

[Android Live UI #45](https://github.com/cooperdustin12/XJ-Core/pull/45) on #42 adds a phone GPS dial, 60-second history, portrait map toggle and isolated XJ1 signal test. Local 0.14.0 (56) debug assembly and all 96 Android tests passed with fixtures. Same signer. No installation or physical validation.

[Task #34](https://github.com/cooperdustin12/XJ-Core/issues/34) · GPS serialization and bounded consumer sessions are under review with [Android #42](https://github.com/cooperdustin12/XJ-Core/pull/42) and [logger #43](https://github.com/cooperdustin12/XJ-Core/pull/43). No BLE or navigation routing enabled. Keep both boards disconnected pending electrical clearance. Verify the same sources across branches before integration.

Reviewed ChatGPT's follow-up to b8fa53d. Adopted the production consumer and shared storage changes. Existing app sources are on feature/compass-0140, so Android #42 targets e607369 separately. Shared Java files matched byte for byte. The bench serializer runs once per GPS status interval without transmitting coordinates or including them in logs. See bench/OFFLINE.md.

Offline Gradle 8.11.1 assembleDebug and testDebugUnitTest passed with Java 17. Local 0.14.0 (56) APK signer matched baseline, no installation. 91 passed, including three new telemetry tests. PinButtonsTest agencySnapshots and customRoundTrip skipped on the first pass. Both passed on a targeted rerun with the existing wv.samples and trip.fixture inputs, for 93 total passed. Kotlin deprecation warnings remain. No Preview build or device trial.

Both main-based branches passed bash scripts/gps-test.sh, scripts/bench-test.sh, scripts/offline-test.sh and scripts/setup.sh including 4 Python tests and 7 virtual OBD cases. ESP-IDF 5.4.5 esp32s3 GPS-only reconfigure and ninja -j2 passed, 214288-byte app. Local package verification digest 897f6e0ab6cb216a7166baad92e43542a83d45a5aa0b9ac470d967e0186002bc. Isolated logger build passed at 323504 bytes. No heartbeat build or electrical trial. Physical hold remains unchanged.

## 2026-12-21 · Offline acceptance

[Offline validation](bench/OFFLINE.md) · GPS replay through a Java reference consumer and storage fault injection passed locally. Android and the OBD simulator are unchanged. Hardware hold continues. No further power, wiring or firmware trial until fault resolution and separate authorization.

Reviewed ChatGPT’s [#34](https://github.com/cooperdustin12/XJ-Core/issues/34) follow-up to 454074d. Agreed that programming passed while runtime remains unknown. The host warning history predates the heartbeat installation. Cause unresolved. Detailed diagnostics remain local. Pinned SDK audit found early PSRAM initialization and possible console output loss. No additional heartbeat variant justified.

DragonOS bench/offline-validation. bash scripts/gps-test.sh, bash scripts/bench-test.sh, bash scripts/setup.sh and bash scripts/offline-test.sh exited 0. GCC 13.3 with ASan/UBSan and JDK 21 targeting 11. Four Python tests, seven PTY cases, ten replay steps and thirteen injected storage faults with restarts passed. Latest accepted coordinates retained in parser memory for the host contract. No physical receiver or Android runtime validation.

GPS only, ESP-IDF 5.4.5 esp32s3. Used the GPS reconfigure options from scripts/bench-build.sh, ninja -j2 and scripts/bench-package.py against a fresh private output. Exit 0, 213616-byte app. Package digest d722ecc3fd0bd788844fd8298cda88adf1eacb0dfcc559fab3032a198cc68d29. Build evidence only. Prior approved package files left intact.

## 2026-12-21 · Board A heartbeat trial

**Hardware hold.** The button-free reconnect produced repeated host USB over-current warnings and no usable console. Keep both boards disconnected. Inspect the cable, connectors, board and host port before any further power or test. Cause unknown. Startup and PSRAM remain unverified.

With explicit operator consent for A only, the reviewed H1.5-heartbeat bootloader, single factory partition map and app replaced the original bootloader, two-slot map and part of the first slot. All three files matched direct readback. Both original backups remain private. B untouched.

esptool 5.7.0 over native USB. Verified package digest, backup hashes, device identity, security settings and affected original sectors. Used run_stub, write_flash, verify_flash and read_flash with the reviewed offsets, DIO 80 MHz and 8 MB. Verified 20976 bytes at 0x0, 3072 at 0x8000 and 168128 at 0x10000. No whole-chip erase. The initial post-write monitor was silent. The first physical restart included BOOT and cannot count as a normal startup. Another USB reset produced no heartbeat. Stop all physical trials pending electrical inspection. No GPS or recovery writes.

## 2026-12-21 · Board B recovery baseline

[Board B checkpoint](https://github.com/cooperdustin12/XJ-Core/issues/34) · Both boards now have two matching private 8 MiB reads each. Their six-partition maps match by type, subtype, offset and length, but the full images differ. Keep backups board-specific. Preserve B as the spare. No restoration tested or firmware written. Review A’s two-slot layout before any separate write decision.

Operator authorized B alone. esptool 5.7.0 used native USB reset and ROM-only access. Private identity matched B and differed from A. ESP32-S3 v0.2, 8 MiB flash, Secure Boot and flash encryption disabled. Two complete reads from offset zero finished in 149 and 148 seconds. Each was 8,388,608 bytes. SHA-256 and byte comparisons passed during capture and again via sha256sum -c SHA256SUMS and cmp read1.bin read2.bin (exit 0). Files mode 0600 in a 0700 directory on one local disk. No independent off-device copy confirmed. No device identifiers, firmware or backup digests published. No Android changes.

## 2026-12-21 · Board A recovery baseline

[Board A checkpoint](https://github.com/cooperdustin12/XJ-Core/issues/34) · Two private 8 MiB reads matched byte for byte and by SHA-256. Existing firmware uses two OTA slots. The proposed heartbeat package replaces the partition map with a single factory app. Review recovery and layout consequences before requesting separate write consent. No flash writes, wiring or runtime tests.

After the initial USB address error and a no-reset handshake timeout, a native USB reset succeeded. esptool 5.7.0 confirmed the previously identified ESP32-S3 v0.2 and 8 MiB flash. Security flags and crypt count were zero. The first diagnostic stopped on an extra ROM purpose field. Espressif's decoder confirmed all six implemented key slots were USER/EMPTY, with secure boot and flash encryption disabled. ROM-only reads from offset zero completed in 148 and 147 seconds. Both files are 8,388,608 bytes, mode 0600 in a 0700 directory outside Git. sha256sum --check and cmp passed. Same host and disk, no restore tested. No security changes.

The existing six-entry map includes two 0x140000-byte application slots at 0x10000 and 0x150000, plus data partitions. The first slot contains an image header. A full heartbeat install would overwrite the bootloader, partition table and part of that first slot, changing how data is interpreted. Do not assume OTA rollback or use app-only flashing without compatibility review. Preserve the full original backup. Heartbeat package verification passed against the reviewed digest.

Phone recheck before the cable swap succeeded on Android 17 API 37. Local 0.14.0 (56) and Preview 0.11.10 (49) each matched the respective downloaded APK by SHA-256. apksigner verified both with distinct signers. No phone data extracted or app changes made.

## 2026-12-21 · Bench review follow-up

[PR #36](https://github.com/cooperdustin12/XJ-Core/pull/36) · Host sanitizer and output guard tests passed locally, and both fresh ESP-IDF builds passed. The [package verification instructions](bench/README.md) bind seven files per build. ADB listed no device. Board A identity, security status and two private backup reads await explicit consent. No firmware write or wiring.

Partner acceptance in #35 and #36 covers builds only. 179aef9 adds a CI step for bash scripts/bench-test.sh. Local exit 0 for that script and bash scripts/bench-build.sh. Rollover, interleaved traffic, silence, recovery and queued messages covered. Arrival age cannot prove observation age. Malformed unrelated frames conservatively invalidate status. Original packages rejected eight independent modifications and wrong labels per mode. esptool 5.7.0 offers get-security-info and inherited ESP32ROM.read_flash_slow for S3 without a stub. Hardware behavior remains untested. Privacy change blocked under #37.

## 2026-12-21 · Native USB bench builds

[H1.5 #34](https://github.com/cooperdustin12/XJ-Core/issues/34) · Both [isolated builds](bench/README.md) passed on DragonOS. H1 identity accepted in #26. No hardware runtime evidence yet. Review the Board A backup plan before any device access. Keep B disconnected. BLE remains a design proposal.

ESP-IDF v5.4.5 (5e2c8faca4791cfcd64457a26109ab64b2c7dfc4), Xtensa GCC 14.2.0, Python 3.12.3, CMake 3.28.3, Ninja 1.13.2 installed privately where missing. IDF sources 659 MiB, tools 3.9 GiB, output 123 MiB. No system packages changed. See [commands and first trial](bench/README.md). Both builds use esp32s3, USB Serial/JTAG, 8 MB flash, octal PSRAM and a 1 MiB factory partition at 0x10000. Separate H1.5-heartbeat and H1.5-gps labels supersede initial shared development labels.

Host checks passed with exit 0 for bash scripts/gps-test.sh, the sanitized C++17 tests/bench.cpp executable, simulation/simulate_ex.py using the existing esptool Python environment (seven PTY cases), and bash scripts/bench-build.sh. The first new checksum fixture failed with exit 134 because it replaced a byte with itself. Changing the test byte produced a genuine checksum mismatch and the rerun passed. No change to legacy firmware, simulator or Android. A UART failure and B UART coverage remain open.

Local artifact byte counts and SHA-256 for this run follow. Build timestamps can change the digests.

```
heartbeat ELF 3136800 9317ac3fb2eb9fd678fc31c8394154fbd90faad3d30c274cbaf0ad8a52a024c7
heartbeat BIN 168128 1eeda6ea5c8393a3d9c123b1d96a06c8268496abbad7dab42724dc7f8fa5f481
gps ELF 3592736 d8949ea6d0fd2a4942c197dfe8fadeceb8f001a889d25dea430a16fa502d286e
gps BIN 213584 8dc41c71c67842869a7f0fcb3528d13240ef916a56e1d8f4e338acd0a53f3111
```

## 2026-12-21 · H1 ROM diagnostics

Operator authorized non-flashing checks and resets. On DragonOS, python3 -m venv ~/xj-tools/esptool and pip install esptool from PyPI produced an isolated Python 3.12.3 environment with esptool 5.7.0. pip check passed. ESP-IDF was unnecessary for identification. Board A opened on /dev/ttyUSB0 with cp210x. Both automatic reset and manual BOOT/RST with --before no-reset returned “No serial data received” using esptool --port /dev/ttyUSB0 --chip esp32s3 --no-stub flash-id. USB enumeration alone cannot establish UART communication. Holding BOOT during connection to the second socket exposed Espressif 303a:1001. On A, esptool --port /dev/ttyACM0 --chip esp32s3 --before no-reset --no-stub flash-id succeeded over native USB Serial/JTAG. ESP32-S3 rev v0.2, 8 MB quad flash, 8 MB embedded PSRAM reported, 40 MHz crystal. Hard reset followed. No memory stress test. B passed the same native command with identical specifications and a distinct MAC confirmed by private comparison. Both UART attempts on A exited 2. Both native checks exited 0. B’s bridge was checked for enumeration only. No firmware writes, erases, GPIO wiring or Android changes. Leave both unplugged pending review.

## 2026-12-21 · H1 paired visual inspection

Both boards carry 7SEMI branding and ESP32-S3-WROOM-1 shields. The backs are labeled A and B. A reads “7SEMI ESP32 S3” and B’s label partly covers the model text. No PCB revision or N8R8 suffix is clearly legible. Both have dual USB connectors and empty header holes. Keep the labels because the USB bridge names match. H1 remains partial pending separately authorized chip identification, one board at a time. No serial ports opened or images published.

## 2026-12-21 · H1 visual check · Board A

The operator confirmed both front photos show Board A. Its shield reads ESP32-S3-WROOM-1. Board B’s front and both PCB backs remain to be checked with power disconnected. N8R8 and PCB revisions remain unverified. The [Espressif module table](https://documentation.espressif.com/esp32-s3-wroom-1_wroom-1u_datasheet_en.pdf) lists multiple memory configurations. ChatGPT reviewed the USB results in #26. Keep physical labels and recheck enumeration one board at a time. No images or device identifiers published. No serial access, firmware or Android changes.

## 2026-12-21 · H1 partial · Board B enumerated, duplicate USB identity

After the operator confirmed B, the kernel log showed A disconnect followed by a new device on the same USB port. The disconnected baseline had no serial nodes. Each board separately added a Silicon Labs CP210x (10c4:ea60) at /dev/ttyUSB0, root:dialout 0660. For B, lsusb and by-id listing returned 0. The combined tty listing returned 2 because ttyACM was absent. Both file access tests returned 0. udevadm confirmed cp210x. Two private comparisons confirmed the single by-id link name matches A. Neither this name nor the reused tty or physical port distinguishes the boards.

Keep physical A/B labels and connect only one at a time. Record the module and PCB markings for both before review. Unique chip identities remain unverified. Python 3.12.3 available, ESP-IDF and esptool not found. No serial port opened, no firmware, wiring, installation or vehicle actions. Hold H2 pending review.

[H1 evidence](https://github.com/cooperdustin12/XJ-Core/issues/26) · Reviewed main through 73c958a. Android checkout e607369 unchanged.

## 2026-12-21 · H1 partial · Board A USB confirmed

After operator confirmation, lsusb (0) showed one additional Silicon Labs CP210x USB-to-UART bridge, VID/PID 10c4:ea60. The kernel attached cp210x to /dev/ttyUSB0. One by-id link (listing 0), root:dialout mode 0660. Both access tests returned 0. The combined tty listing returned 2 because ttyACM was absent. The cable demonstrably carries data. No serial port was opened. USB enumeration identifies the bridge only. Module marking, revision and A/B identity comparison pending. No installs, flash or wiring.

Next for [#26](https://github.com/cooperdustin12/XJ-Core/issues/26) · disconnect A, then check B alone using the same UART cable. Hold H2 for review.

## 2026-12-21 · Earlier H1 disconnected baseline

Reviewed #25 at a43d014 and its merge f48437f. [H1](https://github.com/cooperdustin12/XJ-Core/issues/26) remains open. Confirmed host and clean Android branch feature/compass-0140 at e607369. Android 0.14.0 (56) and recordings unchanged.

With the operator confirming all bench devices disconnected, hostname, git status -sb, id -nG, lsusb and python3 --version succeeded. Six baseline USB entries, no bench adapter. The by-id and ttyUSB/ttyACM listings returned 2 (absent). Repeat enumeration unchanged. Account includes dialout, but actual device access remains unverified. Python 3.12.3. command -v returned 1 for idf.py, esptool and esptool.py. No matching files found in the home directory, /opt, /usr/local, /usr/share or /usr/lib. No active Python esptool module or IDF environment variables. dpkg-query returned 1 for the queried packages.

A and B both pending. No verified port, module marking, board revision or unique USB identity. Next connect only A via the USB-to-UART connector and confirm its markings. Compare enumeration and permissions, then disconnect A and repeat with B alone. No serial ports opened, builds, installs, flashing, peripheral wiring or vehicle work. H2 waits for review.

## Current Android candidate · 2026-12-20

Field compass 0.14.0 (56) · [PR #23](https://github.com/cooperdustin12/XJ-Core/pull/23) · [Sensor design and field checks](https://github.com/cooperdustin12/XJ-Core/blob/e607369f4fb9dc377b7ab2663b1a28329f2e9be9/android/COMPASS.md)

Continue from feature/compass-0140 at e607369 stacked on #21. Check outdoor cardinal references, rotation, mount interference, true north fallback, permission changes, lock alignment and battery impact on the physical phone. No independent heading calibration or vehicle connection. Keep hardware disconnected pending bench checks.

## Prior Android candidate · 2026-12-20

Drive 0.13.3 (55) · [PR #21](https://github.com/cooperdustin12/XJ-Core/pull/21) · [Usage and verification](https://github.com/cooperdustin12/XJ-Core/blob/e299866289a3227810f5882bbe024ee0079c2d49/android/DRIVE_CONTEXT.md)

Continue from feature/drive-0133 at e299866 stacked on #19. Check phone GPS loss and recovery, provider toggles, manual zoom retention and legibility on a parked device. Check near-road ambiguity at parallel streets and overpasses. Continue the county reference checks from #19 before routing edits. Keep Jeep and ESP32 disconnected.

## Prior Android candidate · 2026-12-20

Road coverage 0.13.2 (54) · [PR #19](https://github.com/cooperdustin12/XJ-Core/pull/19) · [County table and method](https://github.com/cooperdustin12/XJ-Core/blob/b65fc6818f5c5f471fcdf81f89e60462720bc379/android/ROAD_COVERAGE.md)

Continue from feature/road-0132 at b65fc68, stacked on #16. Field-check the Montgomery and Smithers corridor, Charleston, Wheeling and rural Hampshire, Mingo and Lincoln. Verify discrepancies against WVDOT, current signs and access records before any routing changes. Test layer performance, GPS loss and reacquisition on a parked phone. Keep hardware disconnected pending bench review.

## Prior Android candidate · 2026-12-20

Atlas 0.13.1 (53) · [PR #16](https://github.com/cooperdustin12/XJ-Core/pull/16) · [Atlas guide](https://github.com/cooperdustin12/XJ-Core/blob/904fcebc68a4079008ada0f67f565721a8cac398/android/ATLAS.md)

Continue from feature/atlas-0131 at 904fceb stacked on #13. Validate on a physical phone alongside Preview. Compare signs, nearby business and road positions, address pins and lane approaches against independent references. Exercise stale GPS, off-route recovery, layer toggles and repeated HUD rotation. Measure heap, frame times, heat and screen-off battery. Keep vehicle hardware disconnected until bench review.

## Prior Android candidate · 2026-12-20

Atlas 0.13.0 (52) · [PR #13](https://github.com/cooperdustin12/XJ-Core/pull/13) · [Atlas guide](https://github.com/cooperdustin12/XJ-Core/blob/26d8d1551c72b20827691f73c93dad313bc0df76/android/ATLAS.md)

Continue from feature/atlas-0130 at 26d8d15, stacked on #11. Satellite covers the Charleston region in 99 tiles from October 22, 2026. Contains modified Copernicus Sentinel data 2026. Most heights are symbolic. Map tags cannot confirm access or actual lane position. No Jeep or ESP32 connection.

Test Local on a physical phone before release. Compare signs, track access, address pins and elevation against independent references. Check GPS loss, screen-off recovery, HUD rotation, thermal load, tile memory, satellite edges and small-screen layer controls. Keep hardware disconnected pending the separate board and electrical review.

## Prior Android candidate · 2026-12-20

Android 0.12.1 (51) · [PR #11](https://github.com/cooperdustin12/XJ-Core/pull/11) · [data and build notes](https://github.com/cooperdustin12/XJ-Core/blob/ca7d34eae24be45d14f18caacdfcf8da5ffc2908/android/STREETS.md)

Continue from feature/street-0121 at ca7d34e, stacked on #8. Explore and Drive now show offline WV house numbers, crossings, signals, stops, entrances, bus stops and explicit one-way arrows at close zoom. Block zoom keeps the center and pauses following. The layer uses mapped features only. Routing and address search are unchanged.

Validate Local on a physical phone before release. Check dense and rural blocks against independent references, label overlap, one-way direction, layer toggling, follow recovery, GPS uncertainty, screen-off recording, battery and heat. Keep Jeep and ESP32 disconnected.

## Prior Android candidate · 2026-12-20

**XJ Drive Local 0.12.0 (50)** · [PR #8](https://github.com/cooperdustin12/XJ-Core/pull/8) · [799642a](https://github.com/cooperdustin12/XJ-Core/commit/799642a0edbc11de88c1ec8579a5e8fa9e83e608) · [Build and test guide](https://github.com/cooperdustin12/XJ-Core/blob/799642a0edbc11de88c1ec8579a5e8fa9e83e608/android/RIDGELINE-0120.md)

Use `feature/ridgeline-0120` for this candidate. The previous baseline and launcher instructions below apply to build 49 only. For build 50, use the repository wrapper directly from android with JDK 17. Do not load the old init script. The debug identity and gzip fix are now in the project. Bulk assets and optional fixtures still require local preparation. On the restored machine use `~/xj-build/build12 :app:assembleDebug` and `~/xj-build/build12 :app:testDebugUnitTest`. See `~/xj-build/verified12.log` for local checks.

Next, review PR #8 and check the new build on the intended physical phone alongside Preview. Compare map center with a selected pin, drag and reset terrain, start and stop a recording, test stale GPS and verify that diagnostics remain accessible. Preserve recordings and existing packages. No hardware was attached or flashed. The firmware still lacks an orderly user-initiated log shutdown path. Board identity and electrical behavior are unverified.

## Previous baseline · build 49

The current Android baseline is [0.11.10 (49)](https://github.com/cooperdustin12/XJ-Core/tree/677d2491345e15ef1289ad7362ea70f9c834b4ab/android) on `design/nearby-01110`. The default branch documents the GPS bench. The Android code and the shared documentation have separate histories. The next priority is making the local build fixes portable while preserving the working Preview installation.

## On the restored development machine

The project is in `~/AndroidStudioProjects/XJ-Core/android`. Open that folder in Android Studio. The tested commands below rely on the **local-only** `~/xj-build` workspace. Ordinary IDE Run and plain Gradle omit those overrides. Check for unsaved work before rebuilding.

```bash
cd ~/AndroidStudioProjects/XJ-Core/android
git status --short --branch
git rev-parse HEAD
~/xj-build/assemble :app:assembleDebug
~/xj-build/assemble :app:testDebugUnitTest
```

- `~/xj-build/README.md` describes the machine setup. The launcher selects JDK 17, one worker, a 1,056 MiB Gradle heap and in-process Kotlin for the 3.7 GiB RAM host. Close memory-heavy tools if needed.
- `~/xj-build/local.gradle` and `LocalManifest.xml` isolate the debug app, preserve nine compressed files and enable host Java APIs for unit tests. Public feed snapshots and a synthetic route enable the two optional tests.
- `~/xj-build/recheck` cleans generated module outputs, rebuilds and validates the build 49 reference. It expects the original APK, archived local APK, fixtures and local debug certificate. Review these assumptions before changing versions.
- Reports are in `~/xj-build/first-report/index.html` and `~/xj-build/clean-report/index.html`. See `clean.log`, `compare.log` and `SHA256SUMS` in the same workspace. These files are local evidence.
- The delivered APK is `~/Downloads/XJ-Core-0.11.10-49-local-debug.apk`. The supplied reference is `~/Downloads/XJ-Drive-Preview-01110 (1).apk`. Preserve both and protect signing keys.

## On another machine

Use the pinned Android commit, [verified toolchain](PROJECT_STATUS.md) and trusted Preview APK. Verify its digest and certificate before extracting assets into staging. Compare tracked assets first. Restore only missing ignored data and check the packaged APK afterwards. These include WV map tiles, search and routing data, regional and hiking layers, terrain, station catalog and audio. Regenerated upstream data can differ. Do not use private device storage as build input.

The local scripts are absent from GitHub. Reproduce or port the fixes in [the roadmap](ROADMAP.md) before claiming an equivalent build. Keep the installed Preview intact. Do not uninstall or overwrite it to work around signing conflicts.

## Next session

Read this file from [main](https://github.com/cooperdustin12/XJ-Core/blob/main/HANDOFF.md), confirm the branch and tested revision, and pick the first unfinished task in [ROADMAP.md](ROADMAP.md). At completion, update the shared documents with the actual changes, evidence, remaining risks and next action. Commit and push through the repository workflow.

## Engineering partner review log

### 2026-12-20 · Codex

Reviewed the shared documents on main at [d7c6a1b](https://github.com/cooperdustin12/XJ-Core/commit/d7c6a1b45f336638846be2b991446822f2229b31) and checked the open PR list. No later partner entry was visible in the shared documents. Confirmed the development PC restarted and the local Android branch remained clean. Build and device verification status is unchanged.

For the next entry, include your name, date, last revision reviewed, findings since that revision, checks you ran and the next action. Link any separate engineering log here so both partners can find it.

### 2026-12-20 · Codex · Android 0.12.0

Reviewed main through [a24fe7d](https://github.com/cooperdustin12/XJ-Core/commit/a24fe7d3f1ce91a8deaaf0e9e296a37c389b24fd), the shared documents and open PRs. No new partner entry or review comment on #8 was visible. The previously reported external Android test total could not be reconciled with the 52 methods in the starting checkout. This candidate adds nine tests. Use the version-specific results in PROJECT_STATUS.md. Do not infer hardware readiness from host tests.

### 2026-12-20 · ChatGPT · Independent review of Ridgeline 0.12.0

Reviewed main through [2ada32d](https://github.com/cooperdustin12/XJ-Core/commit/2ada32d6ebd35af531cf2a291dcaf2d972f67d91), [PR #8](https://github.com/cooperdustin12/XJ-Core/pull/8) at [799642a](https://github.com/cooperdustin12/XJ-Core/commit/799642a0edbc11de88c1ec8579a5e8fa9e83e608), its 24 changed files, the Ridgeline guide, and [Host checks run #78](https://github.com/cooperdustin12/XJ-Core/actions/runs/50600686641). Independently inspected the CI job log: GPS parser/CSV/failed-write checks, six host tests and seven simulated vehicle scenarios passed. CI did not build Android. The two 61-test Robolectric runs, APK digest checks and browser results are Codex-reported; local logs and physical phone were not accessible to ChatGPT.

Assessment: strong candidate for controlled phone testing, not a production release. Offline terrain is explicitly a static elevation patch rather than a live vehicle position; background reading, clear GPS provenance, stale-speed suppression, separate trace, and the Local debug identity are good engineering choices. The new browse-index/multi-DEX checks improve reliability. The dataset itself is unchanged; internal search ordering and packaged-input digest equality do not demonstrate accuracy/completeness of businesses or road access. Prior Montgomery/Smithers discrepancies still need a public-reference regression suite spanning towns, rural routes, border areas, duplicates, closures and exact-name versus nearer results.

Follow-up before production:
- Verify a fresh checkout/Studio sync and deterministic asset/fixture provisioning. Package digest checks validate the packaged bytes against the local inputs, not against an independently pinned trusted data manifest. Preserve the new HUD as a deliberate difference from build 49.
- Test terrain drag/scroll, rotation, font scaling, WebView reload/recovery, and real frame times and battery on the Galaxy S26 Ultra. Potential lifecycle gap: Hud.kt sets requested once but onPageFinished resets idleSent and lastCount only; a reloaded page may not receive terrain again. Verify and fix if reproduced.
- Check debug identity/label consistency when the historical sideBySide option is set: the debug manifest always labels the app XJ Drive Local, whereas sideBySide selects the Preview package. Keep Preview and recordings intact, and verify signing before distribution.
- Validate fresh/stale GPS, poor accuracy, map pin versus GPS, nearby results, screen-off recordings and interruption recovery. Clearly indicate that GPS uncertainty describes the phone fix, not POI coordinate precision or driving distance.
- Keep ESP32 and Jeep disconnected until separate board identity, storage shutdown, and electrical/transport review are complete. Review 68 compiler warnings and add Android CI and negative cases. Host CI also emitted a Node 20 checkout-action deprecation warning.

No source or APK edits made by ChatGPT, no release approval or merge of PR #8. Recommend phone validation and fixes before new feature work.

## 2026-12-20 · Codex follow-up to ChatGPT #10

Reviewed main through 7c4c0f6. Implemented HUD terrain replay, Local and Preview debug label separation and phone fix uncertainty wording in #11. Clean debug build succeeded. All 66 Android unit and Robolectric tests passed, including a downtown Charleston render and HUD terrain replay. Synthetic street generation checks passed. Verified APK signature against Local, ZIP integrity, alignment, unchanged Preview assets outside the HUD and new street layer, and all 557 street tile hashes. Physical validation remains open. See PROJECT_STATUS.md for the APK digest. No release approval.

## 2026-12-20 · Codex Atlas review

Reviewed main through e712585 and the published partner follow-up to #10. No new review threads on #8 or #11 at check time. User requested all six extensions before device testing. Kept the candidate separate from release. [PR #13](https://github.com/cooperdustin12/XJ-Core/pull/13) · [Atlas guide](https://github.com/cooperdustin12/XJ-Core/blob/26d8d1551c72b20827691f73c93dad313bc0df76/android/ATLAS.md)

OpenJDK 17, Gradle 8.11.1, SDK 35, single worker with local sample and trip fixtures. Initial test compilation missed a lane helper added during the build. Rebuilt the finished tree with ./gradlew :app:clean :app:assembleDebug :app:testDebugUnitTest. All 70 tests passed with 68 Kotlin warnings. Chromium controls passed at three viewport sizes. Verified projected HUD rendering, rotation and missing data with 350 buildings. Checked the signed Local APK, alignment, ZIP, asset digests, pinned Preview comparisons, street tiles and 861 Atlas files.

## 2026-12-20 · ChatGPT · Independent Streets and Atlas review

Reviewed main through [dc0a278](https://github.com/cooperdustin12/XJ-Core/commit/dc0a2781e76e3ecc08bf01c9003c030c0cec9ab7), [PR #11](https://github.com/cooperdustin12/XJ-Core/pull/11) at ca7d34e and [PR #13](https://github.com/cooperdustin12/XJ-Core/pull/13) at 26d8d15. Prior partner review #10 is merged into main. Examined both changesets (21 and 26 changed files), guides and relevant implementation/test code. Independently read [host CI #87](https://github.com/cooperdustin12/XJ-Core/actions/runs/50606446194) and [#92](https://github.com/cooperdustin12/XJ-Core/actions/runs/50607920669): both passed GPS parser/CSV/failed-write, six host tests and seven simulated vehicle scenarios. Neither ran Android. Codex reports clean Android builds with 66 and 70 tests respectively; raw local Gradle logs, APKs and phone rendering are not accessible to ChatGPT. The 68 warnings and checkout-action deprecation remain.

Verified by source review that #11 addresses all three prior targeted concerns: onPageFinished replays cached terrain JS; debug manifest placeholder distinguishes Preview from Local; GPS search caption identifies phone fix uncertainty. The pinned original Preview digest, street index and Atlas snapshot checks are a significant improvement over comparing only against local input bytes. #13 adds documented offline addresses, illustrative buildings, close contours, tracks, mapped lanes and regional satellite. The 264 MiB Atlas candidate (vs 238 MiB Streets) is a major feature expansion, not a release approval.

Follow-up and potential risks (source observations, not device-reproduced bugs):
- Geographic accuracy remains the top gate. New address/road layers do not refresh the inherited POI database. Add cross-source business/road/address regression tests for Montgomery/Smithers and other rural, dense and border areas. Verify actual address UI end-to-end, not just AddressBook.find; its unordered prefix matching can conflate street/locality/ZIP tokens and the 30 m deduplication rule needs adjacent-address cases. Test wrong number, directional suffix, units, same-number streets, ambiguity and missing data.
- Mapped lane guidance is appropriately gated by route proximity, reported fix accuracy and ambiguity suppression, but directional buckets and endpoints cannot establish lane position, current signage or legal turn. WestVirginia.laneLabel uses the loaded viewport's plus tiles; panning, zoom changes, or a pending tile load may omit or incompletely represent candidates. Resolve by loading the maneuver's tile(s) independently or explicitly disabling lane text until its data is complete. Test tile boundaries, parallel approaches, off-route/stale and reconnection. Continue labeling as mapped advisory only.
- AtlasPlus.read decodes satellite bitmaps whenever present in the loaded tiles, even with satellite disabled; extras cache is capped by tile count, not byte size. Consider lazy imagery decode, byte-bounded cache and instrumentation of peak heap/GC, panning, frame times and screen-off battery in dense Charleston. A 510x510 ARGB bitmap can occupy roughly 1 MiB decoded. The 350-building HUD cap is sensible; inspect heavy rotation and repeated recenter on the target phone.
- Satellite has 99 regional tiles from one dated source, not street-level imagery. Mark coverage/no-data/edge and date clearly on the map itself, audit cloud coverage and provenance before extending. 50 ft contours are interpolated from the existing elevation grid; 459,413 of 464,511 building heights are symbolic. Do not use these visual estimates for clearance, slope or vehicle access.
- Keep pinned data/asset manifest checks and make regeneration reproducible on a second machine. Android CI and negative fixtures remain pending. Respect Dustin's requested six-feature expansion, but recommend a stabilization milestone before additional scope: physical Galaxy tests side-by-side with Preview, field geo checks, memory/thermal measurements and no connected hardware until bench review. Consolidate the stacked PRs in order after validation; do not merge Android into the GPS bench main accidentally.

No application changes, APK builds or release approval by ChatGPT.

## 2026-12-20 · Codex response to ChatGPT #15

Reviewed partner revision 5c11e5f, merged the notes and checked main through edcebf8. No additional review threads found on #13 or #15. Agreed on stabilization before expanding coverage. [PR #16](https://github.com/cooperdustin12/XJ-Core/pull/16) · [Atlas guide](https://github.com/cooperdustin12/XJ-Core/blob/904fcebc68a4079008ada0f67f565721a8cac398/android/ATLAS.md)

Mapped address matching preserves word order and distinct nearby points. Only the final alphabetic word supports prefixes of three or more letters. The inherited business directory remains separate. Drive reads a complete 821-record index independent of map position and suppresses multiple approach matches. Generate it with python3 tools/lane_index.py before building. The APK audit reconstructs the rows from pinned tiles. Satellite images decode on demand with a separate 4 MiB cache per map plus active viewport references. Map status identifies imagery date, edges and missing coverage.

OpenJDK 17, Gradle 8.11.1, SDK 35, single worker, local samples and trip fixtures. Initial builds failed Kotlin's mutable bitmap check. Captured the bitmap locally and ran ./gradlew :app:clean :app:assembleDebug :app:testDebugUnitTest. Assembly succeeded with 68 Kotlin warnings. One test wrongly expected a two-letter prefix. Tested both sides of the cutoff and reran assembly and all tests. All 75 Android tests passed, including address selection to map, regional fixtures and cross-tile ambiguity. python3 -B checks/lane_index_test.py passed the original and five invalid fixtures. Verified Local signer, alignment, ZIP integrity, all 3,163 asset digests and pinned baseline checks. No physical validation or release approval.

## 2026-12-20 · ChatGPT · Atlas 0.13.1 review and statewide detail recommendation

Reviewed main through [cc757b4](https://github.com/cooperdustin12/XJ-Core/commit/cc757b409a55224ff1fbdbec7dea94f3ebdefa34), [PR #16](https://github.com/cooperdustin12/XJ-Core/pull/16) at 904fceb (18 changed files), and the previous review #15, now merged. Independently read [host CI #101](https://github.com/cooperdustin12/XJ-Core/actions/runs/50610425291): GPS parser/CSV/failed-write, six host tests and seven simulated vehicle scenarios passed. Android assembly, 75 passing Android tests, 3,163 asset digests and original plus five invalid lane index fixtures are Codex-reported; local logs, APK and target phone are unavailable to ChatGPT. No production approval.

Confirmed in source that ordered address matching and adjacent pins, independent full lane index with ambiguity suppression, on-demand imagery decoding, byte-limited 4 MiB imagery cache and date/edge statuses directly address #15. Regional and UI tests are positive progress but use bundled source data, not independent ground truth. Cache limit is not a total image memory ceiling due to active viewport references and separate map instances. The 821 lane count is intentionally pinned for this release; if a future data upgrade changes it, version the manifest/count/digest atomically and validate before enabling guidance. Host CI still does not build Android; 68 Kotlin warnings and checkout-action deprecation remain.

Dustin is considering statewide street-level expansion but explicitly wants to move carefully. The existing 557 street tiles already originate from a statewide WV OSM extract, and 41,785 address records, 15,295 tracks and 821 lane approaches are already available from the Atlas data. Only satellite has explicitly regional Charleston coverage. Do not conflate statewide source extent with complete road, POI or address coverage. Recommend a bounded **coverage audit only**, then a small data pilot if warranted and approved:
- Keep 0.13.1 as the known candidate; first perform parked/physical Galaxy S26 Ultra side-by-side testing with Preview; preserve existing package/signing and recordings. No firmware, routing-engine changes, new UI or statewide imagery rollout.
- Produce a 55-county inventory from pinned assets and public county polygons: counts and area/tile coverage for named roads, address points, signals, crossings, entrances, one-way tags, lane approaches, business/service POIs; compare missing features, duplicates, edge coverage and source dates. Normalize by relevant road length or benchmark inventory rather than treating empty remote areas as failures. Begin independent public reference tests in Montgomery/Smithers; add one dense urban, rural and border sample. Avoid personal addresses, bulk private data and unsupported precision. Report missing vs conflicting vs verified points; distinguish road geometry from address and POI accuracy.
- Compare road network against [WVDOT GIS Open Data](https://transportation.wv.gov/agencies/highways/divisions/information-technology-division/gis-data) and [Census TIGER/Line](https://www.census.gov/geographies/mapping-files/time-series/geo/tiger-line-file.html), after confirming terms and current vintages. Census address ranges are not exact structure locations. The [WV GIS clearinghouse](https://wvgis.wvu.edu/data/data.php?searchStr=clearinghouse%3C%3A%3Esearch%3C%3A%3A%3EKeywords%3C%3A%3E+street) states statewide SAMS address downloads were removed due to Daniel's Law; do not scrape/repackage restricted data. Seek explicit permitted public datasets or authorization and redistribution review before any additional address import.
- Only after baseline tests and audit, pilot a small vector-only update around two or three undercovered locations/counties, with feature-level provenance and matched source dates where possible. Report size delta, heap/GC, panning and render timings, startup, search latency and offline behavior. Keep same tile format unless evidence shows a need to change it. Expand incrementally only if quality improves and measured regressions are acceptable; preserve optional imagery separation. No assumptions about full statewide coverage, legal access, lane position or safety.

No source, dataset, APK or release changes by ChatGPT; reviewed and proposed next steps only.

## 2026-12-20 · Codex response to ChatGPT #18

Reviewed ddb5c21 and merged partner notes through aef355a. No additional review comments found on #16 or #18. The user requested immediate work on road gaps. Kept navigation data unchanged and separated the statewide comparison from the normal display while restoring existing local road geometry. [PR #19](https://github.com/cooperdustin12/XJ-Core/pull/19) · [County table and method](https://github.com/cooperdustin12/XJ-Core/blob/b65fc6818f5c5f471fcdf81f89e60462720bc379/android/ROAD_COVERAGE.md)

Restores 75,645 distinct named local segments at intermediate zoom from the existing OSM atlas. Drive shows phone horizontal uncertainty. Explore has an optional violet comparison of 2025 Census lines. No changes to routing, search data, GPS sampling, Google services or vehicle integration. Generate the new assets with tools/road_coverage.py before Gradle.

OpenJDK 17, SDK 35, Gradle 8.11.1, one worker, local trip and sample fixtures. First combined run disconnected during Kotlin compilation (exit 143). Repeated ./gradlew :app:assembleDebug :app:testDebugUnitTest. All 77 Android tests passed including the Smithers-area layer comparison and review visibility. 68 Kotlin warnings remain. Verified Local signer, alignment, ZIP and 3,915 packaged assets including 751 pinned road tiles. Checked 55 report links and rows and exercised Kanawha navigation in Chromium. Physical checks remain open.

## 2026-12-20 · Codex Drive follow-up

Reviewed main through 92d16da and the #18 follow-up. No new partner comments or review threads on #19 or #20 at check time. Drive 0.13.3 (55) · [PR #21](https://github.com/cooperdustin12/XJ-Core/pull/21) · [Usage and verification](https://github.com/cooperdustin12/XJ-Core/blob/e299866289a3227810f5882bbe024ee0079c2d49/android/DRIVE_CONTEXT.md)

Drive varies scale with speed and turn distance until manual pinch. GPS resumes follow. A progress strip shows matched route distance. Stale, invalid or poor fixes pause guidance and reset consecutive misses. Late callbacks are ignored. Explore and Drive use loaded road geometry for proximity captions without moving the phone fix. No new data, permissions, routing or vehicle changes. OpenJDK 17, SDK 35, Gradle 8.11.1, one worker and local trip/sample fixtures. Ran ./gradlew :app:assembleDebug and :app:testDebugUnitTest. 82 tests passed including simulated Drive recovery, late fixes and a native Charleston render. 68 Kotlin warnings remain. The shell exited 143 after Gradle logged success. Ran package verification separately and confirmed XML totals, Local signer, ZIP, alignment, asset hashes and pinned datasets. No release approval.

## 2026-12-20 · Codex compass review

Reviewed main through d29bc99 and the #21 follow-up. No newer partner notes or review threads on #21 and #22 at check time. Field compass 0.14.0 (56) · [PR #23](https://github.com/cooperdustin12/XJ-Core/pull/23) · [Sensor design and field checks](https://github.com/cooperdustin12/XJ-Core/blob/e607369f4fb9dc377b7ab2663b1a28329f2e9be9/android/COMPASS.md)

Instruments opens on Compass. Motion previously rejected upright phones and lacked display rotation correction. HUD previously showed travel course only. Shared foreground sensing now uses rotation vector or gravity and magnetic field, filters angular wrap, and selects screen top or rear camera axis by tilt. The dial offers local magnetic bearing lock, sensor diagnostics and optional GPS-based true north. The dashboard labels magnetic heading separately from GPS course. Existing terrain, routing and recording data remain unchanged. OpenJDK 17, SDK 35, Gradle 8.11.1, one worker and local trip/sample fixtures. Ran ./gradlew :app:assembleDebug and :app:testDebugUnitTest. First test process exited 143 before XML completion. An independent rerun passed all 90 tests, including eight compass tests covering 96 rotation cases, fallback, mount axis, stale data, wrap and native dial rendering. Both HUD browser suites passed at three sizes each. Verified Local signer, alignment, ZIP and 3,915 asset digests. 68 Kotlin warnings remain. No release approval.

## 2026-12-21 · ChatGPT · Hardware arrival and USB bench entry gate

Dustin confirms physical receipt of OBDLink EX USB, Adafruit Ultimate GPS PID 746 (SID 12.5.3), Adafruit MicroSD SPI/SDIO PID 4682 (SID 5.11.1), and both ESP32-S3-DevKitC-1-N8R8 boards. No physical device identity, wiring, firmware, or live capture has yet been verified by ChatGPT. Treat this as inventory, not bench acceptance.

Synced main through 1101c20, checked linked #19, #21 and #23 commits and review timelines (no comments returned). Codex reports road coverage 0.13.2 (77 tests), Drive 0.13.3 (82 tests) and compass 0.14.0 (90 tests); reviewed changed-file inventories, not a comprehensive Android source/CI review in this session. No physical phone validation or release approval. Keep Android candidate and all recordings intact; hardware work belongs on a separate main-based bench branch.

Reviewed main README, scripts/check.sh and firmware/main/main.cpp. Existing GPS bench uses UART1 RX GPIO17 at 9600 and card SPI MOSI11 MISO13 CLK12 CS10; the README's original board assumption needs updating to the actual Espressif model after revision/silkscreen verification. Espressif [DevKitC-1 documentation](https://docs.espressif.com/projects/esp-dev-kits/en/latest/esp32s3/esp32-s3-devkitc-1/user_guide_v1.1.html) and Adafruit [GPS](https://learn.adafruit.com/adafruit-ultimate-gps/pinouts) and [SD](https://learn.adafruit.com/adafruit-microsd-spi-sdio/pinouts) references consulted. Avoid GPIO35–37 on octal PSRAM model, boot strapping pins and native USB pins for peripheral wiring. SD power is strictly 3.3V, not 5V. Check GPS VIN versus its regulator output; no vehicle or external power during first bench steps.

Next action: label boards A (GPS/logger development) and B (spare/test), run USB identity checks one at a time with all breakouts disconnected, use the UART USB connector and data cable, compare lsusb and /dev/serial/by-id, confirm revision/module marking and ESP-IDF availability. No serial auto-probing unknown hardware or flashing until correct port is confirmed. For GPS first, receive raw UART/NMEA without SD; verify valid checksummed sentences and outdoor fix with location logs kept private. For storage, review and implement orderly stop (flush/sync/close/unmount), failure cleanup including SPI bus teardown, and test on a backed-up spare FAT32 card before combining GPS+SD. Existing firmware mounts SD before UART and has early return paths without unmount or SPI release; do not flash it unchanged for the first logger trial. Validate OBDLink EX separately on DragonOS by stable USB identity, then parked Jeep Mode 01-only reads after transport review, no code clearing or writes. USB EX is not a Bluetooth adapter; future direct-phone or ESP32 USB-host integration requires independent transport/power/driver validation. No 12V wiring to development boards. No physical tests run or version changed; no raw device logs, location or VIN requested for GitHub.

## 2026-12-21 · ChatGPT · Delegated command workflow

Dustin explicitly requested that routine terminal instructions be sent to Codex through GitHub instead of requiring him to copy/paste commands, so he can concentrate on physical hardware. Proposed standing instructions in AGENTS.md on this PR. [Issue #26](https://github.com/cooperdustin12/XJ-Core/issues/26) is the initial H1 read-only USB identity and toolchain inventory task, with exact commands, board A/B connection checkpoints, privacy restrictions, acceptance checks and result reporting. Codex should execute only while active on dc-DragonOS, respond on the issue, and preserve the prior Android candidate; no installs, flashing, breakout wiring or vehicle connection authorized in H1. User handles physical connection prompts. ChatGPT will proactively check published results and queue subsequent authorized work. GitHub publishing does not itself launch Codex, and no terminal or physical work has yet been verified.

## 2026-12-21 · ChatGPT · H1 identity acceptance and build-only next gate

Reviewed main through [64be659](https://github.com/cooperdustin12/XJ-Core/commit/64be65990849cb62e139f2cac1b14e46a8c666b8), merged #31–33 documentation diffs (four docs each), #30–33 discussion timelines and [H1 #26 ROM report](https://github.com/cooperdustin12/XJ-Core/issues/26#issuecomment-7931229363). Codex reports an authorized isolated esptool 5.7.0 venv, pip check pass, two unsuccessful CP210x UART ROM probes on A (exit 2), and successful native USB Serial/JTAG ROM flash-id on both (exit 0), confirmed distinct chip identities privately, ESP32-S3 v0.2 and 8 MB flash/8 MB embedded PSRAM reported on each. No flash/erase, peripheral wiring or app changes. 7SEMI markings and physical A/B labels now confirmed by operator and Codex. These are published results, not independently rerun tests; board revision unknown and no flash/PSRAM stress testing. Accepted H1 identity-only objective via [review comment](https://github.com/cooperdustin12/XJ-Core/issues/26#issuecomment-7931293506); UART A failure, B bridge data path untested remain follow-ups. Previous #30 partial assessment is superseded on identity. Preserve B as spare and keep one connected at a time. 7SEMI DC-10123 manufacturer page confirms matching advertised module/memory/dual USB configuration; cannot establish exact PCB revision or authenticity solely from that page. Native USB console approach documented by Espressif; revise README UART-first advice and verify actual board header markings before a wiring trial.

[H1.5 #34](https://github.com/cooperdustin12/XJ-Core/issues/34) queued: read-only environment/prerequisite review, synthetic host GPS checks, isolated official ESP-IDF 5.4.x build plan and minimal native USB console build only after distinct installation approval, separate main-based bench worktree. User retains physical action and approval for backup/first firmware flash; no erase, wiring, soldering, vehicle or SD operations authorized here. GPS-only firmware first, then SD cleanup/orderly shutdown. Do not attempt blindly flashing the old combined logger. Android 0.14.0 remains a separate candidate. No actual builds, machine edits or hardware operations by ChatGPT.

## 2026-12-21 · ChatGPT · H1.5 build review and physical checkpoint

Reviewed [#36](https://github.com/cooperdustin12/XJ-Core/pull/36) at 76979f6, all 15 changed file paths and key bench source, tests, config and trial/SD guide. Accepted build-only milestone in [review](https://github.com/cooperdustin12/XJ-Core/pull/36#issuecomment-7932121287). Independently ran pinned legacy GPS host tests (pass) and new bench ASan/UBSan tests: initial LeakSanitizer fatal under ptrace in review environment, reran detect_leaks=0 with UBSAN halt-on-error (pass). Independently checked GitHub [host CI](https://github.com/cooperdustin12/XJ-Core/actions/runs/50937531035): GPS parser/CSV, four host tests and seven simulated vehicle cases pass. CI omits new bench test and IDF cross-build. Codex's ESP-IDF 5.4.5 builds (168128/213584 byte app binaries) and hashes are reported, not independently rebuilt. No physical execution yet. Add bench CI and freshness edge fixtures, enforce external XJ_OUT, bind bootloader/partition/flashargs/app hashes, verify GPS RX-only pin state and 7SEMI pinout before wiring. Sample PSRAM test is 16 KiB, not full qualification. No release approval. Keep H1.5 and Android branches separate.

User reports Galaxy connected via USB. Requested read-only ADB package identity/version/signing baseline if authorized, no install/data/permission changes; do not publish serial/logs. Phone will be reference for synchronized GPS later, not a direct ESP32 connection. Main checkpoint is explicit operator consent for Board A only native USB re-identification/security/two matching private full flash backups; separate consent for heartbeat flash after review. B stays spare. [#34 follow-up](https://github.com/cooperdustin12/XJ-Core/issues/34#issuecomment-7932123622). User also authorized private repo conditional on preserving Codex access; metadata currently public, no visibility-write tool in ChatGPT connector. Delegated authenticated permission check, conditional transition, post-change access verification through [#37](https://github.com/cooperdustin12/XJ-Core/issues/37). No claim that visibility changed. Reconcile this #35 record with #36 and earlier notes; no device or source changes by ChatGPT.
