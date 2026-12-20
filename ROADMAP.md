# XJ-Core roadmap

Priorities follow the [verified Android baseline](PROJECT_STATUS.md). Update these items with evidence and a code or PR link as work lands.

## 1. Make the verified build portable

- [ ] Port the local debug identity and asset-preservation step into a reviewed Android change. Keep the standard and Preview identities intact. Verify `hiking.gz`, `ridge.gz`, `wv/car.gz`, and all three levels each of `wv/field*.gz` and `wv/outdoors*.gz` by path and digest in a clean APK.
- [ ] Make the host tests compile with JDK 17 while retaining Android API 35. Provide reproducible public or synthetic fixtures and verify all 52 baseline tests without private paths or skipped cases.
- [ ] Update the legacy nearby check to use the browse index. Scan all DEX files in dashboard and menu checks. Retain negative tests for missing labels and broken categories.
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
