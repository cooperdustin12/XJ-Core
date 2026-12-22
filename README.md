# XJ-Core 0.5.0 | GPS bench prototype

**Continuing Android development?** Start with the [handoff](HANDOFF.md) and [project status](PROJECT_STATUS.md). See the [roadmap](ROADMAP.md), [change history](CHANGELOG.md) and [agent instructions](AGENTS.md). The GPS bench documentation follows.

Keep the previous project intact. To integrate into an existing 0.3 checkout, copy firmware/, tests/gps.cpp and scripts/gps-test.sh and merge README.md and .gitignore. No OBD code changes.

## Run now on Linux
From this directory run **bash scripts/gps-test.sh** with g++ installed. No sudo, hardware, Python packages or real serial devices required. It tests the firmware's C++ sentence parser and CSV writer, checks the saved file and simulates a failed write with Linux /dev/full. The two displayed coordinates are fictional. Test files are temporary.

## Current bench work

See the [isolated heartbeat and GPS builds](bench/README.md) before any hardware work. The combined logger instructions below are historical and require separate wiring and storage review.

## Legacy combined board build
Target ESP-IDF 5.4.x, ESP32-S3. Board build and electrical behavior are unverified. With the ESP-IDF environment activated run

    cd firmware
    idf.py set-target esp32s3
    idf.py build

## Proposed USB bench wiring
Verify silkscreen and pinout for the delivered 7Semi DC-10123 before connecting. Numbers are GPIO labels, not header positions. Disconnect power while wiring. Use a backed-up spare FAT32 card. No vehicle power. Short wires and shared ground.

| Module | Board connection |
|---|---|
| GPS #746 VIN and GND | 3V3 and GND |
| GPS TX | GPIO17 (UART1 RX, 9600 8N1). Leave RX and PPS open |
| SD #4682 3V and GND | 3V3 and GND only, never 5V |
| SD CLK | GPIO12 |
| SD CMD / DI | GPIO11 MOSI |
| SD DAT0 / DO | GPIO13 MISO |
| SD DAT3 / CS | GPIO10 |
| SD DAT1, DAT2 and card detect | Leave open for SPI |

Use the confirmed native USB Serial/JTAG path for the isolated builds after approval. Check the current port and board identity each time. The CP210x names overlap. The legacy combined project has separate console settings and is outside this trial.

## First hardware acceptance test
Look for a new XJ0000.CSV or subsequent number. If mount fails check FAT32 and SPI wiring. Firmware never formats the card. Monitor shows input bytes every five seconds. Zero bytes suggests checking TX and ground. Bytes without fixes can mean the receiver needs a clear sky or the wrong baud is selected. Wait for ten saved fixes. Stop GPS input by covering the antenna until fixes stop or wait for a quiet interval. Disconnect USB power before removing the card. There is no clean shutdown button yet. Use a spare card as unexpected power loss can damage a filesystem even with per-row sync.

Check UTC and position against a known location. Repeat to verify a fresh file and unchanged earlier rows. Logs contain private location history. GP/GN RMC only, year interpreted as 2000–2099. Repeated consecutive UTC seconds suppressed. No dead reckoning, location upload, automatic recovery or OBD merging. If writes fail, logging stops. This is a bench prototype only.

## OBD recorder and simulator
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
