# XJ-Core workflow
Start from main and create a branch per change. Review staged changes with git diff --cached before committing. Keep local settings, coordinates, VINs and vehicle logs private. Use synthetic data in tests and issues.

Run bash scripts/gps-test.sh and bash scripts/setup.sh on Linux. Open a pull request with the reason for the change, verification steps and remaining hardware checks. Host tests do not certify firmware or electrical behavior.

Tags v0.3.0 through v0.5.0 represent imported workspace snapshots. Dates reflect import time. Tag future tested releases with git tag -a vX.Y.Z -m "Release summary" and push the tag explicitly.
