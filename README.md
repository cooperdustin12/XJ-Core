# XJ-Core 0.3.0 | Linux
1997 Cherokee 4.0 automatic. Use a persistent directory on an installed system or persistent live USB. Python 3.10+ recommended. From this folder run

    bash scripts/check.sh
    bash scripts/setup.sh

Setup downloads pyserial 3.5 into a dedicated venv and runs four parser checks and seven virtual serial cases. If venv creation fails on Ubuntu-based systems check python3-venv. Re-run offline with

    .venv/bin/python simulation/simulate_ex.py

EX-SIM-* contains synthetic logs and expected error traces. These tests cannot validate USB, actual baud, ECU protocol or timing. The default baud is a trial value.
For local history use git init then git add . and git commit -m "XJ-Core 0.3.0". No remote is configured.
When the adapter arrives compare check.sh before and after connection. Confirm the new device by unplugging and reconnecting. Only after confirming the adapter, with Jeep parked and ignition on, substitute its full path below.

    .venv/bin/python backend/diagnostics/xjcore.py --ex --port /dev/serial/by-id/REPLACE_ME --baud 115200 --seconds 30

The recorder resets the adapter and requests Mode 01 readings. It does not authenticate the device. Never specify a radio port. Physical runs write XJ-*/samples.csv and session.jsonl. No location data or logs are uploaded.
