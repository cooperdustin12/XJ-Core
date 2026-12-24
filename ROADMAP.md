# XJ-Core roadmap

Priorities follow the [verified Android baseline](PROJECT_STATUS.md). Update these items with evidence and a code or PR link as work lands.

## 2026-12-24 · West Virginia weather

[Android weather #46](https://github.com/cooperdustin12/XJ-Core/pull/46) · Verify county switching offline after restart, date rollover, local consent, rotation and scheduled refresh on a phone. Review provider terms before commercial distribution.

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

## Current priority · Field compass 0.14.0 (56) · [PR #23](https://github.com/cooperdustin12/XJ-Core/pull/23) · [Sensor design and field checks](https://github.com/cooperdustin12/XJ-Core/blob/e607369f4fb9dc377b7ab2663b1a28329f2e9be9/android/COMPASS.md)

Check outdoor cardinal references, rotation, mount interference, true north fallback, permission changes, lock alignment and battery impact on the physical phone. No independent heading calibration or vehicle connection. Keep hardware disconnected pending bench checks.

## Carried forward · Drive 0.13.3 (55) · [PR #21](https://github.com/cooperdustin12/XJ-Core/pull/21) · [Usage and verification](https://github.com/cooperdustin12/XJ-Core/blob/e299866289a3227810f5882bbe024ee0079c2d49/android/DRIVE_CONTEXT.md)

Check phone GPS loss and recovery, provider toggles, manual zoom retention and legibility on a parked device. Check near-road ambiguity at parallel streets and overpasses. Continue the county reference checks from #19 before routing edits. Keep Jeep and ESP32 disconnected.

## Carried forward · Road coverage 0.13.2 (54) · [PR #19](https://github.com/cooperdustin12/XJ-Core/pull/19) · [County table and method](https://github.com/cooperdustin12/XJ-Core/blob/b65fc6818f5c5f471fcdf81f89e60462720bc379/android/ROAD_COVERAGE.md)

- Field-check the Montgomery and Smithers corridor, Charleston, Wheeling and rural Hampshire, Mingo and Lincoln. Verify discrepancies against WVDOT, current signs and access records before any routing changes. Test layer performance, GPS loss and reacquisition on a parked phone. Keep hardware disconnected pending bench review.
- Investigate sparse searchable address coverage separately. Check source terms and dates before adding public data. Audit imagery edges, duplicated road aliases and performance against build 53 before release.

## Carried forward · Atlas 0.13.1 (53) · [PR #16](https://github.com/cooperdustin12/XJ-Core/pull/16) · [Atlas guide](https://github.com/cooperdustin12/XJ-Core/blob/904fcebc68a4079008ada0f67f565721a8cac398/android/ATLAS.md)

- Validate on a physical phone alongside Preview. Compare signs, nearby business and road positions, address pins and lane approaches against independent references. Exercise stale GPS, off-route recovery, layer toggles and repeated HUD rotation. Measure heap, frame times, heat and screen-off battery. Keep vehicle hardware disconnected until bench review.
- Add repeatable Android CI and check data regeneration on a second machine. Audit imagery clouds and edge pixels before expansion. The new tests verify behavior against the bundled data only.

## Carried forward · Atlas 0.13.0 (52) · [PR #13](https://github.com/cooperdustin12/XJ-Core/pull/13) · [Atlas guide](https://github.com/cooperdustin12/XJ-Core/blob/26d8d1551c72b20827691f73c93dad313bc0df76/android/ATLAS.md)

- Test Local on a physical phone before release. Compare signs, track access, address pins and elevation against independent references. Check GPS loss, screen-off recovery, HUD rotation, thermal load, tile memory, satellite edges and small-screen layer controls. Keep hardware disconnected pending the separate board and electrical review.
- Expand licensed satellite coverage beyond the Charleston region after checking cloud masks, device memory and tile boundaries. Improve measured height coverage and validate turn-lane data against signage.

## Carried forward · Android 0.12.1 (51) · [PR #11](https://github.com/cooperdustin12/XJ-Core/pull/11) · [data and build notes](https://github.com/cooperdustin12/XJ-Core/blob/ca7d34eae24be45d14f18caacdfcf8da5ffc2908/android/STREETS.md)

- Validate Local on a physical phone before release. Check dense and rural blocks against independent references, label overlap, one-way direction, layer toggling, follow recovery, GPS uncertainty, screen-off recording, battery and heat. Keep Jeep and ESP32 disconnected.
- Add repeatable geographic regression cases, negative asset tests and Android CI. Review compiler warnings and the host checkout action deprecation flagged in #10.
- Align the basemap and street extract dates on the next data refresh.

## Carried forward · Ridgeline 0.12.0

- [ ] Review [PR #8](https://github.com/cooperdustin12/XJ-Core/pull/8) against the Android branch, then run the physical checks below. Verify drag responsiveness, vertical scrolling, font scaling, stale GPS, screen-off recovery and diagnostics access.
- [ ] Verify a clean Studio sync with a second environment and repeat the package checks. The candidate uses the existing geographic snapshot.
- [ ] Before any firmware trial, identify delivered boards, review storage error cleanup and design an orderly stop for logging. Keep bench and vehicle work separate.

## 1. Make the verified build portable

- [x] Port the local debug identity and asset-preservation step into a reviewed Android change. Keep the standard and Preview identities intact. Verify `hiking.gz`, `ridge.gz`, `wv/car.gz`, and all three levels each of `wv/field*.gz` and `wv/outdoors*.gz` by path and digest in a clean APK.
- [ ] Make the host tests compile with JDK 17 while retaining Android API 35. Provide reproducible public or synthetic fixtures and verify all 52 baseline tests without private paths or skipped cases.
- [x] Update the legacy nearby check to use the browse index. Scan all DEX files in dashboard and menu checks.
- [ ] Add explicit negative fixtures for missing labels and broken categories.
- [ ] Document trusted asset recovery and regeneration, checksums, licensing and version compatibility. Verify a fresh checkout on a second machine. Keep large assets and credentials outside Git.
- [ ] Add Android validation to CI when appropriate inputs are available. Report host checks and Android checks separately.

## 2. Validate on the physical test phone

- [ ] Confirm ADB authorization, installed package IDs, versions and signing certificates. Preserve Preview and its recordings. Verify the local package launches alongside Preview.
- [ ] Test precise location, notifications, screen-off recording, rotation, interruption recovery, saved trips and GPX export. Verify offline maps and routing, nearby search after panning, audio and battery behavior during a long session. Record anonymized outcomes only.
- [ ] Resolve signing continuity before distributing any Preview update. Verify certificate match and increasing version code. The local debug build is for testing.

## 3. Follow-up work

- [ ] Review the 69 Kotlin warnings, especially Hud.kt line 49 and deprecated window APIs.
- [ ] Reconcile the historical Android README with the tested build process and review older PR test notes against current evidence.
- [ ] Review the 1,809 directory points outside generalized boundaries with source geometry before deciding whether changes are warranted.
