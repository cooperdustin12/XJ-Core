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
