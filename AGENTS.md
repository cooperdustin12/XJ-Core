# XJ-Core working agreement

## Before starting

Read [HANDOFF.md](HANDOFF.md), [PROJECT_STATUS.md](PROJECT_STATUS.md), [ROADMAP.md](ROADMAP.md), [CHANGELOG.md](CHANGELOG.md) and [CONTRIBUTING.md](CONTRIBUTING.md). Check the latest versions on [main](https://github.com/cooperdustin12/XJ-Core/tree/main) even if the working branch predates these files. Treat chat history as context and verify claims against the relevant commit and current checkout.

Check Git status, branch, HEAD, upstream and pending work. Preserve unrelated edits. Confirm the target component before choosing a base. The Android source snapshot is on a separate branch. Avoid replacing that work with the older bench tree.

## With each completed change

- Explain significant source changes, compatibility decisions, affected versions, alternatives considered where relevant and outstanding risks. Link to the code commit or PR. Never invent a version bump.
- Update [PROJECT_STATUS.md](PROJECT_STATUS.md) for the current state, append a dated entry to [CHANGELOG.md](CHANGELOG.md), adjust [ROADMAP.md](ROADMAP.md) tasks, and refresh [HANDOFF.md](HANDOFF.md) with the next safe action. Change this file when the workflow changes.
- Record build commands, toolchain, results, skips, failures, local overrides and what remains untested. Distinguish host, simulated Android and physical-device evidence. Preserve failed checks and explain any replacement checks.
- Review the diff and stage documentation with the completed work. Commit and push to the appropriate branch and follow the repository PR workflow. If the code branch is separate from main, send a linked documentation update to main as well. Reconcile concurrent documentation edits before publishing. Verify the remote result and report any unpublished changes.
- Keep keys, signing material, credentials, personal locations, tracks, VINs and device logs private. Keep generated assets, APKs and machine settings out of source control. Use synthetic or public test inputs.

Other tools must explicitly read and update these files. A new chat does not automatically receive the latest repository state.
