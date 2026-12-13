# XJ-Core workflow
Start from main and create a branch per change. Review staged changes with git diff --cached before committing. Keep local settings, coordinates, VINs and vehicle logs private. Use synthetic data in tests and issues.

Run bash scripts/gps-test.sh and bash scripts/setup.sh on Linux. Open a pull request with the reason for the change, verification steps and remaining hardware checks. Host tests do not certify firmware or electrical behavior.

## Imported snapshots

The GitHub history was reconstructed from local releases. Dates reflect import time. Start from a fresh clone of this repository. The earlier offline bundle has separate commit IDs.

| Release | GitHub commit |
| --- | --- |
| v0.3.0 | 44b65c17b0c9c44266ab7c66b094930b21fae5b8 |
| v0.4.0 | fa5fc56e3fb30e8a43db38199e61eebb0a3bb0b3 |
| v0.5.0 | 0d9c8462abe6bb2a61b633aabba4c22baa2c3b99 |

To create the missing release tags from a fresh clone, first check existing tags with `git tag --list`. Skip any that already exist.

```bash
git tag -a v0.3.0 44b65c17b0c9c44266ab7c66b094930b21fae5b8 -m "Imported v0.3.0 snapshot"
git tag -a v0.4.0 fa5fc56e3fb30e8a43db38199e61eebb0a3bb0b3 -m "Imported v0.4.0 snapshot"
git tag -a v0.5.0 0d9c8462abe6bb2a61b633aabba4c22baa2c3b99 -m "Imported v0.5.0 snapshot"
git push origin refs/tags/v0.3.0 refs/tags/v0.4.0 refs/tags/v0.5.0
```
