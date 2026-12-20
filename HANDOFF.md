# XJ-Core handoff for ChatGPT and development tools

**Last verified 2026-12-20.** Read the latest [status](PROJECT_STATUS.md), [change history](CHANGELOG.md), [roadmap](ROADMAP.md) and [working agreement](AGENTS.md) on main before continuing. Check newer commits and PRs for work since this entry.

## Start here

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
