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
